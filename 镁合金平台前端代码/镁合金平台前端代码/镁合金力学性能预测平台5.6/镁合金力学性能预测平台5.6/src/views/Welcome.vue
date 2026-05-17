<template>
  <div class="main">
    <div id="particles-js"></div>
    <div class="content-wrapper">
      <div class="title">镁合金性能-裂纹-温度预测识别集成系统</div>
      <el-button type="primary" class="btn" @click="Login">欢迎使用</el-button>
    </div>
  </div>
</template>

<script>
import "particles.js";

export default {
  mounted () {
    this.loadParticles();
  },
  methods: {
    Login () {
      this.$router.push('login')
    },
    // 加载粒子特效
    loadParticles () {
      particlesJS("particles-js", {
        particles: {
          number: {
            value: 60,
            density: {
              enable: true,
              value_area: 800,
            },
          },
          color: {
            value: "#409EFF", // 蓝色粒子
          },
          shape: {
            type: "circle",
          },
          opacity: {
            value: 0.6,
          },
          size: {
            value: 4
          },
          line_linked: {
            enable: true,
            distance: 160,
            color: "#a0cfff", // 浅蓝色连线
            opacity: 0.5,
            width: 1.5,
          },
          move: {
            enable: true,
            speed: 2.5,
            direction: "none",
            random: false,
            straight: false,
            out_mode: "out",
            attract: {
              enable: true,
            },
          },
        },
        interactivity: {
          detect_on: "canvas",
          events: {
            onhover: {
              enable: true,
              mode: "grab",
            },
            onclick: {
              enable: true,
              mode: "push",
            },
          },
          modes: {
            grab: {
              distance: 140,
              line_linked: {
                opacity: 0.8
              }
            },
            push: {
              particles_nb: 3,
            },
          },
        },
        retina_detect: true,
      });
    },
  }
}
</script>

<style lang="less" scoped>
.main {
  /* 现代感的白色/浅灰渐变底色 */
  background: linear-gradient(135deg, #fdfbfb 0%, #ebedee 100%);
  height: 100vh;
  width: 100vw;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  overflow: hidden;
  animation: fadeIn 1.2s ease-in-out;
}

/* 粒子背景层 */
#particles-js {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

/* 居中内容容器 */
.content-wrapper {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 50px; /* 调整标题和按钮之间的间距 */
}

/* 淡入效果 */
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* 顶部标题样式 */
.title {
  font-size: 56px;
  font-weight: 800;
  color: #1a5699; /* 更加融洽的主题蓝灰色 */
  text-shadow: 2px 4px 10px rgba(0, 0, 0, 0.08);
  text-align: center;
  line-height: 1.3;
  letter-spacing: 3px;
  animation: titleFadeIn 1.2s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}

@keyframes titleFadeIn {
  from {
    opacity: 0;
    transform: translateY(-30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 按钮样式 - 现代简约风 */
.btn {
  width: 240px;
  height: 60px;
  background: linear-gradient(135deg, #409EFF 0%, #288ee0 100%) !important;
  border: none !important;
  border-radius: 30px; /* 圆角按钮 */
  font-size: 22px !important;
  font-weight: bold !important;
  letter-spacing: 2px;
  color: #ffffff !important;
  box-shadow: 0 8px 20px rgba(64, 158, 255, 0.35); /* 发光阴影 */
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  animation: btnFadeIn 1.5s ease-out;
}

.btn:hover {
  background: linear-gradient(135deg, #66b1ff 0%, #3498db 100%) !important;
  transform: translateY(-3px); /* 悬浮微动 */
  box-shadow: 0 12px 24px rgba(64, 158, 255, 0.5) !important;
  color: #ffffff !important;
}

.btn:active {
  transform: translateY(1px);
  box-shadow: 0 4px 10px rgba(64, 158, 255, 0.3);
}

@keyframes btnFadeIn {
  0% { opacity: 0; transform: translateY(20px); }
  50% { opacity: 0; transform: translateY(20px); }
  100% { opacity: 1; transform: translateY(0); }
}
</style>