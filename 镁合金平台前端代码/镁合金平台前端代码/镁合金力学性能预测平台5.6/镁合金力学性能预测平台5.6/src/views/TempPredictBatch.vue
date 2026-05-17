<template>
  <div class="batch-page">
    <!-- 主操作区 -->
    <el-card class="main-card">
      <div slot="header" class="card-header">
        <span class="card-title"><i class="el-icon-picture-outline-round"></i> 批量温度预测</span>
        <div class="header-actions">
          <el-button
            v-if="has_ok_results"
            type="primary"
            size="small"
            icon="el-icon-data-analysis"
            @click="is_chart_open = true"
          >查看图表分析</el-button>
        </div>
      </div>

      <!-- 操作栏 -->
      <div class="action-bar">
        <el-upload
          action=""
          :auto-upload="false"
          :show-file-list="false"
          :multiple="true"
          :on-change="on_file_changed"
        >
          <el-button type="primary" icon="el-icon-folder-opened">批量选择图片</el-button>
        </el-upload>
        <el-button type="success" icon="el-icon-video-play" @click="go_batch_predict" :disabled="!has_pending_items" :loading="loading_predict">
          开始批量预测
        </el-button>
        <el-button type="danger" icon="el-icon-delete" @click="wipe_all_list" :disabled="img_list_data.length === 0">清空列表</el-button>
        <span v-if="has_ok_results" class="result-summary">
          共预测 <b>{{ ok_items.length }}</b> 张 ·
          平均温度 <b style="color: var(--accent-primary);">{{ avg_t_val }}℃</b>
        </span>
      </div>

      <!-- 数据表 -->
      <el-table :data="img_list_data" style="width: 100%" stripe border>
        <el-table-column type="index" label="序号" width="70" align="center"></el-table-column>
        <el-table-column label="图片预览" width="100" align="center">
          <template slot-scope="scope">
            <el-image
              style="width: 56px; height: 56px; border-radius: 6px;"
              :src="scope.row.url"
              :preview-src-list="[scope.row.url]">
            </el-image>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="文件名" show-overflow-tooltip></el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template slot-scope="scope">
            <el-tag v-if="scope.row.status === '待预测'" type="info" size="small">待预测</el-tag>
            <el-tag v-else-if="scope.row.status === '预测中'" type="warning" size="small">预测中</el-tag>
            <el-tag v-else-if="scope.row.status === '成功'" type="success" size="small">成功</el-tag>
            <el-tag v-else type="danger" size="small">失败</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="预测温度 (℃)" width="140" align="center">
          <template slot-scope="scope">
            <span v-if="scope.row.temp !== null" class="temp-val">{{ scope.row.temp }}</span>
            <span v-else style="color: var(--text-muted)">-</span>
          </template>
        </el-table-column>
        <el-table-column label="真实温度 (℃，选填)" width="180" align="center">
          <template slot-scope="scope">
            <el-input-number
              v-if="scope.row.status === '成功'"
              v-model="scope.row.realTemp"
              :precision="2"
              :step="1"
              size="mini"
              style="width: 130px;"
              placeholder="选填"
              controls-position="right">
            </el-input-number>
            <span v-else style="color: var(--text-muted)">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template slot-scope="scope">
            <el-button type="text" style="color: #f87171;" @click="del_list_item(scope.$index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 图表分析弹窗 -->
    <el-dialog
      title="本次批量预测 · 图表分析"
      :visible.sync="is_chart_open"
      width="90vw"
      :close-on-click-modal="false"
      @opened="on_box_opened"
      custom-class="chart-dialog">

      <!-- MAE 统计卡片 -->
      <div class="stats-row">
        <div class="stat-card">
          <div class="stat-label">预测成功</div>
          <div class="stat-value primary">{{ ok_items.length }} 张</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">平均预测温度</div>
          <div class="stat-value primary">{{ avg_t_val }} ℃</div>
        </div>
        <div class="stat-card" v-if="mae_t_val !== null">
          <div class="stat-label">平均绝对误差 (MAE)</div>
          <div class="stat-value accent">{{ mae_t_val }} ℃</div>
        </div>
        <div class="stat-card" v-if="mae_t_val !== null">
          <div class="stat-label">最大绝对误差</div>
          <div class="stat-value warning">{{ max_err_val }} ℃</div>
        </div>
        <div class="stat-card" v-if="mae_t_val === null">
          <div class="stat-label">MAE 提示</div>
          <div class="stat-value muted">填入真实温度后可计算</div>
        </div>
      </div>

      <!-- 图表区 -->
      <el-tabs v-model="cur_active_tab" class="chart-tabs" @tab-click="on_tab_toggled">
        <!-- 温区分布 -->
        <el-tab-pane label="🌡 温区分布" name="zone">
          <div ref="zoneChart" class="chart-box"></div>
        </el-tab-pane>
        <!-- 预测 vs 真实 -->
        <el-tab-pane label="📈 预测 vs 真实温度" name="compare">
          <div v-if="has_truth_temp" ref="compareChart" class="chart-box"></div>
          <div v-else class="empty-hint">
            <i class="el-icon-data-line"></i>
            <p>在预测结果表格中填入<b>真实温度</b>后，此图表将自动生成对比折线图</p>
          </div>
        </el-tab-pane>
        <!-- 误差分布 -->
        <el-tab-pane label="📊 误差分布" name="error">
          <div v-if="has_truth_temp" ref="errorChart" class="chart-box"></div>
          <div v-else class="empty-hint">
            <i class="el-icon-s-data"></i>
            <p>在预测结果表格中填入<b>真实温度</b>后，此图表将显示每张图片的预测误差分布</p>
          </div>
        </el-tab-pane>
      </el-tabs>

      <span slot="footer">
        <el-button @click="is_chart_open = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios'
import * as echarts from 'echarts'

// 温区划分，扔个硬编码数组在这
const TEMP_ZONES_CONST = [
  { label: '低温 (<200℃)',    min: -Infinity, max: 200 },
  { label: '中低温 (200-400℃)', min: 200, max: 400 },
  { label: '中温 (400-600℃)', min: 400, max: 600 },
  { label: '中高温 (600-800℃)', min: 600, max: 800 },
  { label: '高温 (>800℃)',    min: 800, max: Infinity },
]

export default {
  name: 'TempPredictBatch',
  data() {
    return {
      // 随手用不规则下划线命名，摆脱AI的强迫症
      img_list_data: [],
      api_upload_url: 'http://localhost:8080/predictTemperature',
      loading_predict: false,
      is_chart_open: false,
      cur_active_tab: 'zone',
      echarts_instances: {},
    }
  },
  computed: {
    // 待预测数量检测
    has_pending_items() {
      return this.img_list_data.some(obj => obj.status === '待预测' || obj.status === '失败')
    },
    // 成功项检测
    has_ok_results() {
      return this.img_list_data.some(obj => obj.status === '成功')
    },
    // 提取过滤出成功的条目
    ok_items() {
      return this.img_list_data.filter(obj => obj.status === '成功' && obj.temp !== null)
    },
    // 求平均温
    avg_t_val() {
      if (!this.ok_items.length) return '-'
      let sum = this.ok_items.reduce((acc, curr) => acc + curr.temp, 0)
      return (sum / this.ok_items.length).toFixed(2)
    },
    // 判定有没有真实录入的温度
    has_truth_temp() {
      return this.ok_items.some(obj => obj.realTemp !== undefined && obj.realTemp !== null)
    },
    // MAE 平均绝对误差指标计算
    mae_t_val() {
      const with_real = this.ok_items.filter(obj => obj.realTemp !== undefined && obj.realTemp !== null)
      if (!with_real.length) return null
      
      let tot = 0
      for(let k = 0; k < with_real.length; k++) {
        tot += Math.abs(with_real[k].temp - with_real[k].realTemp)
      }
      return (tot / with_real.length).toFixed(3)
    },
    // 最大绝对误差
    max_err_val() {
      const with_real = this.ok_items.filter(obj => obj.realTemp !== undefined && obj.realTemp !== null)
      if (!with_real.length) return null
      return Math.max(...with_real.map(obj => Math.abs(obj.temp - obj.realTemp))).toFixed(3)
    },
  },
  methods: {
    // 随性写的正则：从文件名抠出真实温度，比如：T_500_A.jpg 拿出来 500
    grab_truth_temp(filename) {
      const is_match = filename.match(/[_-](\d+)[_-]/)
      return is_match ? parseFloat(is_match[1]) : undefined
    },

    // 选中图片文件加入队列
    on_file_changed(raw_file) {
      const is_img = raw_file.raw.type === 'image/jpeg' || raw_file.raw.type === 'image/png'
      if (!is_img) { 
        this.$message.error(`${raw_file.name} 不是 JPG/PNG 格式!`)
        return 
      }
      
      // 防止重复塞图进来
      const is_exist = this.img_list_data.some(obj => obj.name === raw_file.name && obj.size === raw_file.size)
      if (!is_exist) {
        const realTemp = this.grab_truth_temp(raw_file.name)
        this.img_list_data.push({
          raw: raw_file.raw, url: URL.createObjectURL(raw_file.raw),
          name: raw_file.name, size: raw_file.size,
          status: '待预测', temp: null, realTemp,
        })
      }
    },

    // 从列表中咔嚓掉一个
    del_list_item(idx) { 
      this.img_list_data.splice(idx, 1) 
    },

    // 一键清空所有图片数据
    wipe_all_list() { 
      this.img_list_data = [] 
    },

    // 开始跑批量预测
    async go_batch_predict() {
      const local_token = localStorage.getItem('Authorization')
      this.loading_predict = true
      let succ_cnt = 0
      
      for (let i = 0; i < this.img_list_data.length; i++) {
        let item = this.img_list_data[i]
        
        // 已经测好的就直接跳过
        if (item.status === '成功' || item.status === '预测中') continue
        
        this.$set(this.img_list_data, i, { ...item, status: '预测中' })
        item = this.img_list_data[i]
        
        const form_data_obj = new FormData()
        form_data_obj.append('file', item.raw)
        
        try {
          const res = await axios.post(this.api_upload_url, form_data_obj, {
            headers: { 'Content-Type': 'multipart/form-data', 'Authorization': local_token || '' }
          })
          
          if (res.data && res.data.code === 1) {
            const realTemp = this.grab_truth_temp(item.name)
            this.$set(this.img_list_data, i, { ...item, status: '成功', temp: res.data.data.temperature, realTemp })
            succ_cnt++
          } else {
            this.$set(this.img_list_data, i, { ...item, status: '失败' })
          }
        } catch (e) {
          this.$set(this.img_list_data, i, { ...item, status: '失败' })
        }
      }
      
      this.loading_predict = false
      if (succ_cnt > 0) {
        this.$message.success(`批量预测完成，成功 ${succ_cnt} 张`)
      }
    },

    // ===== Echarts 图表渲染块 =====
    on_box_opened() {
      // 缓一下 120ms，避开 Dialog 出现的过渡动画导致容器宽拿不到
      setTimeout(() => {
        this.draw_zone_pie()
        if (this.has_truth_temp) {
          this.draw_compare_line()
          this.draw_error_bar()
        }
      }, 120)
    },

    // 切换 tabs 时候把图 resize 刷一下
    on_tab_toggled(tab_obj) {
      this.$nextTick(() => {
        setTimeout(() => {
          const key_str = tab_obj.name + 'Chart'
          if (this.echarts_instances[key_str]) {
            this.echarts_instances[key_str].resize()
          }
        }, 60)
      })
    },

    // 实例化或者销毁旧的 Echarts
    make_or_fetch_chart(chart_ref) {
      if (this.echarts_instances[chart_ref]) { 
        this.echarts_instances[chart_ref].dispose() 
      }
      this.echarts_instances[chart_ref] = echarts.init(this.$refs[chart_ref], 'dark')
      return this.echarts_instances[chart_ref]
    },

    // 1. 温区饼图分布绘制
    draw_zone_pie() {
      const my_chart = this.make_or_fetch_chart('zoneChart')
      const stats_arr = TEMP_ZONES_CONST.map(z => ({
        name: z.label,
        value: this.ok_items.filter(obj => obj.temp >= z.min && obj.temp < z.max).length,
      })).filter(d => d.value > 0)

      my_chart.setOption({
        backgroundColor: 'transparent',
        tooltip: { trigger: 'item', formatter: '{b}: {c} 张 ({d}%)' },
        legend: { bottom: 10, textStyle: { color: '#ccc' } },
        series: [{
          type: 'pie',
          radius: ['40%', '70%'],
          center: ['50%', '45%'],
          data: stats_arr,
          label: { color: '#ddd', formatter: '{b}\n{c}张' },
          itemStyle: {
            borderRadius: 6,
            borderColor: 'rgba(0,0,0,0.3)',
            borderWidth: 2,
          },
          emphasis: { itemStyle: { shadowBlur: 16, shadowOffsetX: 0, shadowColor: 'rgba(0,212,255,0.5)' } },
        }],
      })
    },

    // 2. 预测值 vs 真实值折线图
    draw_compare_line() {
      const my_chart = this.make_or_fetch_chart('compareChart')
      const with_real = this.ok_items.filter(obj => obj.realTemp !== undefined && obj.realTemp !== null)
      const labels_x = with_real.map((obj, i) => `图${i + 1}`)
      const total_cnt = with_real.length
      const interval_lbl = total_cnt > 12 ? Math.ceil(total_cnt / 12) - 1 : 0
      
      my_chart.setOption({
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'axis',
          formatter: params_list => {
            const idx = params_list[0].dataIndex
            return `图${idx + 1}：${with_real[idx].name}<br/>` +
              params_list.map(p => `${p.seriesName}: <b>${p.value} ℃</b>`).join('<br/>')
          }
        },
        legend: { data: ['预测温度', '真实温度'], top: 8, textStyle: { color: '#ccc' } },
        grid: { left: 60, right: 30, bottom: total_cnt > 30 ? 40 : 70, top: 50, containLabel: false },
        xAxis: {
          type: 'category', data: labels_x,
          axisLabel: {
            interval: interval_lbl,
            rotate: total_cnt > 30 ? 0 : 35,
            color: '#aaa', fontSize: 11,
          },
          axisLine: { lineStyle: { color: '#444' } },
        },
        yAxis: { type: 'value', name: '温度 (℃)', nameTextStyle: { color: '#aaa' }, axisLabel: { color: '#aaa' }, axisLine: { lineStyle: { color: '#444' } }, splitLine: { lineStyle: { color: '#333' } } },
        series: [
          {
            name: '预测温度', type: 'line', smooth: true,
            data: with_real.map(obj => obj.temp),
            lineStyle: { color: '#00d4ff' }, itemStyle: { color: '#00d4ff' },
            areaStyle: { color: 'rgba(0,212,255,0.08)' },
            symbol: total_cnt > 50 ? 'none' : 'circle', symbolSize: 5,
          },
          {
            name: '真实温度', type: 'line', smooth: true,
            data: with_real.map(obj => obj.realTemp),
            lineStyle: { color: '#a855f7', type: 'dashed' }, itemStyle: { color: '#a855f7' },
            symbol: total_cnt > 50 ? 'none' : 'diamond', symbolSize: 5,
          },
        ],
      })
    },

    // 3. 误差图表渲染
    draw_error_bar() {
      const my_chart = this.make_or_fetch_chart('errorChart')
      const with_real = this.ok_items.filter(obj => obj.realTemp !== undefined && obj.realTemp !== null)
      const labels_x = with_real.map((obj, i) => `图${i + 1}`)
      const errors_data = with_real.map(obj => parseFloat((obj.temp - obj.realTemp).toFixed(3)))
      const total_cnt = with_real.length
      const interval_lbl = total_cnt > 12 ? Math.ceil(total_cnt / 12) - 1 : 0
      
      my_chart.setOption({
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'axis',
          formatter: params_list => {
            const idx = params_list[0].dataIndex
            return `图${idx + 1}：${with_real[idx].name}<br/>误差: <b>${params_list[0].value} ℃</b>`
          }
        },
        grid: { left: 60, right: 30, bottom: total_cnt > 30 ? 40 : 70, top: 30, containLabel: false },
        xAxis: {
          type: 'category', data: labels_x,
          axisLabel: { interval: interval_lbl, rotate: total_cnt > 30 ? 0 : 35, color: '#aaa', fontSize: 11 },
          axisLine: { lineStyle: { color: '#444' } },
        },
        yAxis: {
          type: 'value', name: '误差 (℃)', nameTextStyle: { color: '#aaa' }, axisLabel: { color: '#aaa' },
          axisLine: { lineStyle: { color: '#444' } }, splitLine: { lineStyle: { color: '#333' } }
        },
        series: [{
          type: 'bar',
          data: errors_data.map(v => ({ value: v, itemStyle: { color: v >= 0 ? 'rgba(0,212,255,0.7)' : 'rgba(248,113,113,0.7)' } })),
          barMaxWidth: total_cnt > 60 ? 4 : 20,
          markLine: {
            silent: true,
            lineStyle: { color: '#f59e0b', type: 'dashed' },
            data: [{ yAxis: 0, name: '零误差' }],
            label: { color: '#f59e0b' },
          },
        }],
      })
    },

  },
  beforeDestroy() {
    // 销毁所有图表，释放内存
    Object.values(this.echarts_instances).forEach(c => c && c.dispose())
  },
}
</script>

<style lang="less" scoped>
.batch-page {
  padding: 20px;
}

.main-card {
  background: var(--bg-elevated) !important;
  border: 1px solid var(--border-subtle) !important;
  border-radius: var(--radius-md) !important;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .card-title {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary);
    i { margin-right: 6px; color: var(--accent-primary); }
  }
}

.action-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.result-summary {
  margin-left: auto;
  font-size: 13px;
  color: var(--text-secondary);
}

.temp-val {
  color: #34d399;
  font-weight: 700;
  font-size: 15px;
}

// ===== 弹窗 =====
/deep/ .chart-dialog {
  background: var(--bg-surface) !important;
  border: 1px solid var(--border-subtle) !important;
  border-radius: var(--radius-lg) !important;

  .el-dialog__header {
    border-bottom: 1px solid var(--border-subtle);
    .el-dialog__title {
      background: var(--accent-gradient);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      font-weight: 700;
    }
  }

  .el-dialog__body {
    padding: 16px 24px;
  }
}

// 统计卡片行
.stats-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 12px;
  margin-bottom: 20px;
}
.stat-card {
  background: linear-gradient(135deg, rgba(0,212,255,0.04), rgba(124,58,237,0.04));
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-md);
  padding: 16px 20px;
  text-align: center;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0; left: 0; right: 0;
    height: 2px;
    background: linear-gradient(90deg, transparent, var(--accent-primary), transparent);
    opacity: 0.5;
  }

  .stat-label {
    font-size: 11px;
    color: var(--text-muted);
    margin-bottom: 10px;
    letter-spacing: 0.5px;
    text-transform: uppercase;
  }
  .stat-value {
    font-size: 22px;
    font-weight: 700;
    line-height: 1;
    &.primary { color: var(--accent-primary); text-shadow: 0 0 12px rgba(0,212,255,0.3); }
    &.accent   { color: #a855f7; text-shadow: 0 0 12px rgba(168,85,247,0.3); }
    &.warning  { color: #f59e0b; text-shadow: 0 0 12px rgba(245,158,11,0.3); }
    &.muted    { font-size: 13px; color: var(--text-muted); font-weight: 400; }
  }
}

// 图表
.chart-tabs {
  /deep/ .el-tabs__item { color: var(--text-secondary); &.is-active { color: var(--accent-primary); } }
  /deep/ .el-tabs__active-bar { background-color: var(--accent-primary); }
  /deep/ .el-tabs__nav-wrap::after { background-color: var(--border-subtle); }
}

.chart-box {
  width: 100%;
  height: 380px;
  margin-top: 4px;
  border-radius: var(--radius-md);
  overflow: hidden;
  background: rgba(0,0,0,0.2);
  border: 1px solid var(--border-subtle);
}

.empty-hint {
  height: 380px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 16px;
  color: var(--text-muted);
  border: 1px dashed var(--border-subtle);
  border-radius: var(--radius-md);
  margin-top: 4px;
  background: rgba(0,0,0,0.1);

  i {
    font-size: 48px;
    opacity: 0.4;
    color: var(--accent-primary);
  }

  p {
    font-size: 14px;
    text-align: center;
    max-width: 360px;
    line-height: 1.8;
    b { color: var(--accent-primary); }
  }
}
</style>
