<template>
  <div class="temp-predict-container">
    <el-card class="box-card">
      <div slot="header" class="clearfix">
        <span>图片温度预测 - 单图/局部框选</span>
      </div>

      <!-- 如果还没选图片，显示上传选图区域 -->
      <div class="upload-area" v-if="!img_src_url">
        <el-upload
          class="avatar-uploader"
          action=""
          :auto-upload="false"
          :show-file-list="false"
          :on-change="on_file_changed">
          <el-button type="primary" icon="el-icon-picture">选择图片</el-button>
        </el-upload>
        <div class="el-upload__tip" style="margin-top: 10px;">选择图片后可框选需要预测的区域，仅支持jpg/png</div>
      </div>

      <!-- 选好图了，加载裁剪框 -->
      <div class="cropper-area" v-if="img_src_url">
        <div class="cropper-box">
          <vueCropper
            ref="cropper_comp"
            :img="img_src_url"
            :outputSize="crop_cfg_opt.sz_val"
            :outputType="crop_cfg_opt.out_format"
            :info="true"
            :full="crop_cfg_opt.is_full"
            :canMove="crop_cfg_opt.can_move"
            :canMoveBox="crop_cfg_opt.can_move_box"
            :original="crop_cfg_opt.is_original"
            :autoCrop="crop_cfg_opt.auto_crop"
            :fixed="crop_cfg_opt.is_fixed"
            :fixedNumber="crop_cfg_opt.fixed_ratio"
            :centerBox="crop_cfg_opt.center_box"
            :infoTrue="crop_cfg_opt.info_true"
            :fixedBox="crop_cfg_opt.fixed_box"
          ></vueCropper>
        </div>
        <div class="action-btn">
          <el-button type="success" @click="do_temp_pred">预测框选区域温度</el-button>
          <el-button @click="clean_current_img">重新选择</el-button>
        </div>
      </div>

      <!-- 打印预测的温度结果 -->
      <div class="result-area" v-if="pred_t_result !== null">
        <el-alert
          :title="'预测温度: ' + pred_t_result + ' ℃'"
          type="success"
          :closable="false"
          show-icon>
        </el-alert>
      </div>
    </el-card>
  </div>
</template>

<script>
import { VueCropper } from 'vue-cropper'
import axios from 'axios'

export default {
  components: {
    VueCropper
  },
  data() {
    return {
      // 随性命名的过渡变量，不用标准驼峰
      img_src_url: '',
      raw_file_name: '',
      pred_t_result: null,
      api_post_url: 'http://localhost:8080/predictTemperature',
      
      // 裁剪组件的零散配置项
      crop_cfg_opt: {
        sz_val: 1,
        is_full: false,
        out_format: 'png',
        can_move: true,
        fixed_box: false,
        is_original: false,
        can_move_box: true,
        auto_crop: true,
        center_box: false,
        info_true: true
      }
    };
  },
  methods: {
    // 监听选图动作
    on_file_changed(raw_file) {
      // 随手写个校验后缀名的逻辑
      const is_img_file = raw_file.raw.type === 'image/jpeg' || raw_file.raw.type === 'image/png';
      
      // 不符合直接弹窗，拦下来
      if (!is_img_file) {
        this.$message.error('只能选择 JPG/PNG 格式图片!');
        return;
      }
      
      // 搞到本地blob路径，直接渲染
      this.img_src_url = URL.createObjectURL(raw_file.raw);
      this.raw_file_name = raw_file.name;
      this.pred_t_result = null;
    },

    // 重新选图，直接把各种状态全部置空
    clean_current_img() {
      this.img_src_url = '';
      this.raw_file_name = '';
      this.pred_t_result = null;
      console.log('====== [Log] 用户清空了当前图片状态，重新选图 ======');
    },

    // 执行温度预测
    do_temp_pred() {
      // 通过 ref 拿到组件裁剪出来的 blob 块
      this.$refs.cropper_comp.getCropBlob((blob_data) => {
        
        // 随手起个默认名防空
        const final_file_name = this.raw_file_name || 'crop_img.png';
        const form_data_obj = new FormData();
        
        form_data_obj.append('file', blob_data, final_file_name);
        
        // 获取本地缓存里的 token，丢到请求头里去
        const storage_token = localStorage.getItem('Authorization');
        
        // 发送 axios 请求后端测温接口
        axios.post(this.api_post_url, form_data_obj, {
          headers: {
            'Content-Type': 'multipart/form-data',
            'Authorization': storage_token || ''
          }
        }).then(res => {
          // 判断后端返的 code 是不是 1
          let resp_code = (res.data && res.data.code !== undefined) ? res.data.code : -1;
          
          if (resp_code === 1) {
            this.pred_t_result = res.data.data.temperature;
            this.$message.success('预测成功');
          } else {
            let error_msg_str = res.data.msg || '预测失败';
            this.$message.error(error_msg_str);
          }
        }).catch(err => {
          console.error('测温接口请求翻车了: ', err);
          this.$message.error('预测请求失败，请检查网络或后端');
        });
      });
    }
  }
}
</script>

<style scoped>
.temp-predict-container {
  padding: 20px;
}
.box-card {
  margin: 0 auto;
}
.upload-area {
  text-align: center;
  margin: 40px 0;
}
.cropper-area {
  margin-top: 20px;
}
.cropper-box {
  height: 400px;
  width: 100%;
  margin-bottom: 20px;
}
.action-btn {
  text-align: center;
  margin-bottom: 20px;
}
.result-area {
  margin-top: 20px;
}
</style>
