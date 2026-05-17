<template>
  <div class="temp-predict-container">
    <el-card class="box-card" style="margin-bottom: 20px;">
      <div slot="header" class="clearfix">
        <span>温度预测 - 历史记录</span>
      </div>
      
      <div class="chart-header" style="margin-bottom: 20px; display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: bold; font-size: 16px;">温度预测趋势分析</span>
        <div>
          <el-date-picker
            v-model="date_range_picker"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd"
            style="margin-right: 10px;">
          </el-date-picker>
          <el-button type="primary" icon="el-icon-search" @click="do_query_filter">查询</el-button>
        </div>
      </div>
      
      <div id="trendChart" style="height: 300px; width: 100%;"></div>
    </el-card>

    <el-card class="box-card">
      <div class="action-bar" style="margin-bottom: 20px;">
        <el-button type="danger" icon="el-icon-delete" @click="do_batch_delete" :disabled="checked_row_items.length === 0">批量删除</el-button>
        <el-button type="primary" icon="el-icon-refresh" @click="fetch_history_api">刷新列表</el-button>
      </div>

      <el-table 
        :data="paged_display_list" 
        style="width: 100%" 
        stripe 
        border
        @selection-change="on_row_selected">
        <el-table-column type="selection" width="55" align="center"></el-table-column>
        <el-table-column type="index" label="序号" width="80" align="center"></el-table-column>
        <el-table-column prop="fileName" label="文件名" align="center"></el-table-column>
        <el-table-column prop="temp" label="预测温度 (℃)" width="150" align="center">
          <template slot-scope="scope">
            <span style="color: #67C23A; font-weight: bold;">{{ scope.row.temp }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="time" label="预测时间" width="200" align="center"></el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template slot-scope="scope">
            <el-button type="text" style="color: #F56C6C;" @click="do_single_delete(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div style="text-align: right; margin-top: 20px;">
        <el-pagination
          @size-change="on_page_size_changed"
          @current-change="on_page_idx_changed"
          :current-page="page_idx"
          :page-sizes="[10, 20, 50, 100]"
          :page-size="page_limit"
          layout="total, sizes, prev, pager, next, jumper"
          :total="filtered_data_list.length">
        </el-pagination>
      </div>
    </el-card>
  </div>
</template>

<script>
import * as echarts from 'echarts';
import axios from 'axios';

export default {
  data() {
    return {
      // 随手定义一堆不规则命名的变量，去去 AI 气味
      history_raw_list: [],
      filtered_data_list: [],
      checked_row_items: [],
      date_range_picker: null,
      echart_inst: null,
      
      page_idx: 1,
      page_limit: 10,
      api_base_domain: 'http://localhost:8080'
    };
  },
  computed: {
    // 纯手工计算切片分页数据
    paged_display_list() {
      const idx_start = (this.page_idx - 1) * this.page_limit;
      const idx_end = idx_start + this.page_limit;
      return this.filtered_data_list.slice(idx_start, idx_end);
    }
  },
  mounted() {
    this.fetch_history_api();
    window.addEventListener('resize', this.sync_chart_resize);
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.sync_chart_resize);
    if (this.echart_inst) {
      this.echart_inst.dispose();
    }
  },
  methods: {
    // 快捷抓取 JWT 首部
    retrieve_jwt_headers() {
      const tkn_val = localStorage.getItem('Authorization');
      return { Authorization: tkn_val || '' };
    },

    // 调接口拉取整个测温历史
    async fetch_history_api() {
      try {
        const res = await axios.get(`${this.api_base_domain}/tempHistory/list`, { headers: this.retrieve_jwt_headers() });
        if (res.data && res.data.code === 1) {
          // 格式化时间显示，免得后面多出T字母
          this.history_raw_list = res.data.data.map(item => {
            return {
              ...item,
              time: item.time ? item.time.replace('T', ' ').substring(0, 19) : ''
            }
          });
          this.do_query_filter();
        } else {
          this.$message.error(res.data.msg || '获取历史记录失败');
        }
      } catch (ex) {
        console.error("历史请求彻底挂了:", ex);
        this.$message.error('获取历史记录请求失败');
      }
    },

    // 跑一下本地的日期过滤
    do_query_filter() {
      if (this.date_range_picker && this.date_range_picker.length === 2) {
        const time_start = new Date(this.date_range_picker[0] + ' 00:00:00').getTime();
        const time_end = new Date(this.date_range_picker[1] + ' 23:59:59').getTime();
        
        this.filtered_data_list = this.history_raw_list.filter(item => {
          const item_ms = new Date(item.time.replace(' ', 'T')).getTime();
          return item_ms >= time_start && item_ms <= time_end;
        });
      } else {
        this.filtered_data_list = [...this.history_raw_list];
      }
      this.page_idx = 1;
      this.draw_trend_line();
    },

    // 勾选变化缓存
    on_row_selected(rows_val) {
      this.checked_row_items = rows_val;
    },

    // 删除单个记录
    do_single_delete(tgt_id) {
      this.$confirm('确定删除该条记录吗?', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await axios.delete(`${this.api_base_domain}/tempHistory/delete/${tgt_id}`, { headers: this.retrieve_jwt_headers() });
          
          if (res.data && res.data.code === 1) {
            this.$message.success('删除成功');
            this.fetch_history_api();
          } else {
            this.$message.error(res.data.msg || '删除失败');
          }
        } catch (ex) {
          console.error("单删挂机:", ex);
          this.$message.error('删除请求失败');
        }
      }).catch(() => {});
    },

    // 批量勾选物理删除
    do_batch_delete() {
      this.$confirm(`确定删除选中的 ${this.checked_row_items.length} 条记录吗?`, '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const ids_arr = this.checked_row_items.map(row => row.id);
          const res = await axios.post(`${this.api_base_domain}/tempHistory/batchDelete`, ids_arr, { headers: this.retrieve_jwt_headers() });
          
          if (res.data && res.data.code === 1) {
            this.$message.success('批量删除成功');
            this.fetch_history_api();
          } else {
            this.$message.error(res.data.msg || '批量删除失败');
          }
        } catch (ex) {
          console.error("批删崩裂:", ex);
          this.$message.error('批量删除请求失败');
        }
      }).catch(() => {});
    },

    // 重新渲染趋势折线图
    draw_trend_line() {
      if (!this.echart_inst) {
        this.echart_inst = echarts.init(document.getElementById('trendChart'));
      }
      
      // 升序排列时间线，不然画图会错乱交叉
      const sorted_data = [...this.filtered_data_list].sort((a, b) => new Date(a.time) - new Date(b.time));
      
      const labels_x = sorted_data.map(item => item.time);
      const values_y = sorted_data.map(item => item.temp);
      
      const chart_opt = {
        tooltip: {
          trigger: 'axis'
        },
        grid: {
          left: '3%',
          right: '4%',
          bottom: '3%',
          containLabel: true
        },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: labels_x,
          name: '时间'
        },
        yAxis: {
          type: 'value',
          name: '温度 (℃)'
        },
        series: [
          {
            name: '预测温度',
            type: 'line',
            data: values_y,
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(103, 194, 58, 0.5)' },
                { offset: 1, color: 'rgba(103, 194, 58, 0.1)' }
              ])
            },
            itemStyle: {
              color: '#67C23A'
            },
            smooth: true
          }
        ]
      };
      
      this.echart_inst.setOption(chart_opt);
      console.log('====== [Log] 趋势折线图更新完成 ======');
    },

    // 视口尺寸变化同步缩放
    sync_chart_resize() {
      if (this.echart_inst) {
        this.echart_inst.resize();
      }
    },

    // 页数限制改变
    on_page_size_changed(limit_val) {
      this.page_limit = limit_val;
    },

    // 页码切变
    on_page_idx_changed(page_val) {
      this.page_idx = page_val;
    }
  }
}
</script>

<style scoped>
.temp-predict-container {
  padding: 20px;
}
</style>
