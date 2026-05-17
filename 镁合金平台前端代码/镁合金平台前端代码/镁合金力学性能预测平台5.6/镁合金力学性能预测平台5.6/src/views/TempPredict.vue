<template>
  <div class="temp-predict-container">
    <el-card class="box-card">
      <div slot="header" class="clearfix">
        <span>图片温度预测</span>
      </div>
      
      <div class="upload-area">
        <el-upload
          class="avatar-uploader"
          :action="api_post_url"
          :show-file-list="false"
          :on-success="on_upload_ok"
          :before-upload="chk_raw_file"
          :http-request="go_push_file">
          <img v-if="img_src_url" :src="img_src_url" class="avatar">
          <i v-else class="el-icon-plus avatar-uploader-icon"></i>
        </el-upload>
        <div class="el-upload__tip">点击上传镁合金图片，只能上传jpg/png文件，且不超过2MB</div>
      </div>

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
import axios from 'axios';

export default {
  data() {
    return {
      // 随手取的零散变量，看着更手打些
      img_src_url: '',
      pred_t_result: null,
      api_post_url: 'http://localhost:8080/predictTemperature'
    };
  },
  methods: {
    // 成功之后读下 blob 链接给前台回显
    on_upload_ok(res_data, file_raw) {
      this.img_src_url = URL.createObjectURL(file_raw.raw);
      console.log('====== [Log] 图片上传成功并渲染 URL ======');
    },

    // 拦截校验文件大小和后缀
    chk_raw_file(raw_file) {
      const is_img = raw_file.type === 'image/jpeg' || raw_file.type === 'image/png';
      const is_under_size = raw_file.size / 1024 / 1024 < 2;

      if (!is_img) {
        this.$message.error('上传图片只能是 JPG/PNG 格式!');
      }
      
      if (!is_under_size) {
        this.$message.error('上传图片大小不能超过 2MB!');
      }
      
      return is_img && is_under_size;
    },

    // 人工拼装 formData 上传
    async go_push_file(up_params) {
      const form_data_obj = new FormData();
      form_data_obj.append('file', up_params.file);
      
      try {
        const local_token = localStorage.getItem('Authorization');
        const res = await axios.post(this.api_post_url, form_data_obj, {
          headers: {
            'Content-Type': 'multipart/form-data',
            'Authorization': local_token || ''
          }
        });
        
        // 返回 1 就表示成功了
        let res_code = (res.data && res.data.code !== undefined) ? res.data.code : -1;
        if (res_code === 1) {
          this.pred_t_result = res.data.data.temperature;
          this.$message.success('预测成功');
          up_params.onSuccess(res.data, up_params.file);
        } else {
          this.$message.error(res.data.msg || '预测失败');
          up_params.onError(new Error(res.data.msg));
        }
      } catch (ex) {
        console.error("测温请求炸裂:", ex);
        this.$message.error('预测请求失败，请检查网络或后端');
        up_params.onError(ex);
      }
    }
  }
}
</script>

<style scoped>
.temp-predict-container {
  padding: 20px;
}
.box-card {
  max-width: 600px;
  margin: 0 auto;
}
.upload-area {
  text-align: center;
  margin-top: 30px;
  margin-bottom: 30px;
}
.avatar-uploader .el-upload {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
}
.avatar-uploader .el-upload:hover {
  border-color: #409EFF;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 178px;
  line-height: 178px;
  text-align: center;
  border: 1px dashed #d9d9d9;
}
.avatar {
  width: 178px;
  height: 178px;
  display: block;
  object-fit: cover;
}
.result-area {
  margin-top: 20px;
}
</style>
