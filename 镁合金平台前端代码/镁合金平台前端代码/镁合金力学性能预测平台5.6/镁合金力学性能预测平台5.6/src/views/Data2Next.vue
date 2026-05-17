<template>
  <div class="data2next-container">
    <h2 class="page-title">请选择您需要的模型</h2>
    <div class="model-container">
      <!-- 左侧 BP 部分 -->
      <div class="model-box left">
        <h3 class="model-title">BP</h3>
        <!-- '选我'按钮在最下方 -->
        <el-button type="primary" @click="goToNextPage('bp')">选我</el-button>
      </div>

      <!-- 中间 PSO 部分 -->
      <div class="model-box right">
        <h3 class="model-title">PSO</h3>
        <!-- '选我'按钮在最下方 -->
        <el-button type="primary" @click="goToNextPage('pso')">选我</el-button>
      </div>

   
     
    </div>
  </div>
</template>

<script>
export default {
  name: "Data2Next",
  methods: {
    // 点击“选我”按钮时跳转到相应的页面
    goToNextPage(model) {
      if (model === 'bp') {
        this.$router.push('/bpModel2'); // 跳转到 BP 模型的页面
      } else if (model === 'pso') {
        this.$router.push('/psoModel2'); // 跳转到 PSO 模型的页面
      } else if (model === 'ga') {
        this.$router.push('/psobpModel2'); // 跳转到 GA 模型的页面
      }
    }
  }
};
</script>

<style scoped>
/* 整个页面的容器 */
.data2next-container {
  width: 100%;
  padding: 20px;
  box-sizing: border-box;
}

.page-title {
  text-align: center;
  font-size: 24px;
  margin-bottom: 30px;
}

.model-container {
  display: flex;
  justify-content: space-between;
}

.model-box {
  width: 30%;
  padding: 20px;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
  display: flex; /* 使得容器为flex布局 */
  flex-direction: column; /* 垂直排列内容 */
  justify-content: space-between; /* 让内容分布在容器中 */
  word-wrap: break-word; /* 防止长文本溢出并自动换行 */
  white-space: normal; /* 确保文本能够自动换行 */
}

.model-box h3 {
  text-align: center;
  font-size: 20px;
  margin-bottom: 20px;
}

.model-description {
  font-size: 16px;
  text-align: left; /* 修改这里，将文本对齐方式改为左对齐 */
  margin-bottom: 20px;
  flex-grow: 1; /* 让描述区域扩展并占据剩余空间 */
}

.el-button {
  width: 100%;
  font-size: 16px;
  margin-top: auto; /* 将按钮推到容器底部 */
}

.left {
  background-color: #f0f9eb;
}

.middle {
  background-color: #f6f9fc;
}

.right {
  background-color: #fef6f3;
}
</style>
