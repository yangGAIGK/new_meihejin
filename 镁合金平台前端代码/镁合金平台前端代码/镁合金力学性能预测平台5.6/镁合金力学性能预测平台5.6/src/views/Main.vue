<template>
  <el-container class="home-container">
    <!-- 第一行：Logo + 右侧用户信息 -->
    <el-header style="height: 60px;" class="top-bar">
      <div class="header-left">
        <div class="logo-icon">⬡</div>
        <div class="header-title">
          <span class="title-main">镁合金性能-裂纹-温度预测识别集成系统</span>
          <span class="title-sub">MAGNESIUM ALLOY ANALYSIS PLATFORM</span>
        </div>
      </div>
      <div class="header-right">
        <div class="user-info">
          <img :src="avatar_show_url" class="avatar" alt="avatar" @error="e => e.target.src = def_logo" />
          <div class="online-dot"></div>
        </div>
        <el-button class="logout-btn" @click="action_logout">
          <i class="el-icon-switch-button"></i> 退出
        </el-button>
      </div>
    </el-header>

    <!-- 第二行：横向导航菜单 -->
    <div class="nav-bar">
      <Aside></Aside>
    </div>

    <!-- 主内容区 -->
    <el-main>
      <router-view></router-view>
    </el-main>
  </el-container>
</template>

<script>
import Aside from '@/components/Aside.vue';
import axios from 'axios';
import { mapState, mapActions } from 'vuex';

export default {
  name: 'Main',
  components: {
    Aside
  },
  data() {
    return {
      // 随手定义个全局状态加载锁
      busy_loading: false,
      def_logo: "https://tyut123.oss-cn-hangzhou.aliyuncs.com/logo.jpeg",
    };
  },
  computed: {
    ...mapState('user', ['avatar']),
    // 决定头像展示什么，没设置就上默认图
    avatar_show_url() {
      return this.avatar || this.def_logo;
    }
  },
  created() {
    // 顺手把网络请求拦截器安上
    this.init_http_interceptors();
    // 捞一下用户的详细资料
    this.load_user_profile();
  },
  methods: {
    ...mapActions('user', ['updateAvatar', 'clearUserData']),

    // 装配下全局 http 拦截器
    init_http_interceptors() {
      axios.interceptors.request.use(cfg_req => {
        const local_token = localStorage.getItem('Authorization');
        if (local_token) {
          cfg_req.headers['Authorization'] = local_token;
        }
        return cfg_req;
      });

      axios.interceptors.response.use(
          res_obj => res_obj,
          err_obj => {
            // 发现 401 说明没有登录或者过期，立马强退
            if (err_obj.response?.status === 401) {
              this.clean_user_session();
            }
            return Promise.reject(err_obj);
          }
      );
    },

    // 调后端抓个人信息，顺便缓存头像到本地
    async load_user_profile() {
      try {
        const token_val = this.fetch_auth_token();
        const res_u = await axios.get("http://localhost:8080/user/info", {
          headers: { Authorization: token_val },
        });

        if (res_u.data?.username) {
          let u_avatar = res_u.data.avatar || this.def_logo;
          
          // 对比下是不是相对路径，如果是拼个前缀
          if (u_avatar && !u_avatar.startsWith("http")) {
            if (u_avatar.startsWith("//")) {
              u_avatar = "http:" + u_avatar;
            } else if (!u_avatar.includes("://")) {
              u_avatar = "http://localhost:8080" + u_avatar;
            }
          }
          
          // 加个时间戳缓存戳，防止浏览器强行 cache 不更新头像
          const avatar_refresh = u_avatar + "?t=" + new Date().getTime();
          this.updateAvatar(avatar_refresh);
        } else {
          throw new Error("获取用户信息失败");
        }
      } catch (ex) {
        console.error("抓取资料扑街了:", ex);
        if (ex.response?.status === 401) {
          this.clean_user_session();
        } else {
          this.$message.error("获取用户信息失败，请检查网络或后端服务是否正常运行");
        }
      }
    },

    // 校验下上传的头像是否符合 2M JPG 的硬性要求
    chk_upload_avatar(raw_file) {
      const is_jpg = raw_file.type === "image/jpeg";
      const is_under_limit = raw_file.size / 1024 / 1024 < 2;

      if (!is_jpg) {
        this.$message.error("只能上传JPG格式图片!");
        return false;
      }
      if (!is_under_limit) {
        this.$message.error("图片大小不能超过2MB!");
        return false;
      }
      return true;
    },

    // 上传头像到文件 OSS/DB 后台
    async push_new_avatar({ file }) {
      try {
        this.busy_loading = true;
        
        const form_data_obj = new FormData();
        form_data_obj.append("file", file);

        const res = await axios.post(
            "http://localhost:8080/user/upload",
            form_data_obj,
            {
              headers: {
                'Content-Type': 'multipart/form-data',
                Authorization: this.fetch_auth_token(),
              }
            }
        );

        if (res.data?.code === 1) {
          let u_avatar = res.data.data;
          if (!u_avatar.startsWith('http')) {
            if (u_avatar.startsWith('//')) {
              u_avatar = "http:" + u_avatar;
            } else if (!u_avatar.includes("://")) {
              u_avatar = "http://localhost:8080" + u_avatar;
            }
          }
          const avatar_refresh = u_avatar + "?t=" + new Date().getTime();
          this.updateAvatar(avatar_refresh);
          this.$message.success("头像上传成功");
        } else {
          const err_tip = res.data?.msg ? res.data.msg : "头像上传失败";
          this.$message.error(err_tip);
        }
      } catch (ex) {
        console.error("头像推失败了:", ex);
        let err_tip = "头像上传失败，请重试";
        if (ex.response) {
          err_tip = ex.response.data.msg || err_tip;
        }
        this.$message.error(err_tip);
        
        if (ex.response?.status === 401) {
          this.clean_user_session();
        }
      } finally {
        this.busy_loading = false;
      }
    },

    // 简单做个双重密码的一致性核对，不复杂
    chk_double_pwd(rule_item, val, callback) {
      if (val !== this.passwordForm.new_pwd) {
        callback(new Error("两次输入的新密码不一致"));
      } else {
        callback();
      }
    },

    // 提交更正用户名/头像资料
    async go_update_info() {
      try {
        this.busy_loading = true;
        const valid_ok = await this.$refs.profileForm.validate();
        
        if (valid_ok) {
          const token_val = this.fetch_auth_token();
          const data_updated = {
            username: this.profile.username,
            UserUrl: this.profile.UserUrl.split('?')[0],
          };

          await axios.put(
              "http://localhost:8080/user/update",
              data_updated,
              {
                headers: {
                  Authorization: token_val,
                },
              }
          );

          this.$message.success("修改成功");
        } else {
          this.$message.error("表单验证失败");
        }
      } catch (ex) {
        console.error("修改失败：", ex);
        if (ex.response?.status === 401) {
          this.$message.error("登录已过期，请重新登录");
          this.$router.push("/login");
        } else {
          const err_tip = `修改失败，状态码: ${ex.response?.status}，错误信息: ${ex.response?.data?.msg || "未知错误"}`;
          this.$message.error(err_tip);
        }
      } finally {
        this.busy_loading = false;
      }
    },

    // 弹出改密弹窗框
    popup_pwd_box() {
      this.passwordDialogVisible = true;
    },

    // 改密码表单提交
    async go_submit_new_pwd() {
      try {
        this.busy_loading = true;
        const valid_ok = await this.$refs.passwordForm.validate();
        
        if (valid_ok) {
          const token_val = this.fetch_auth_token();
          const headers = {
            Authorization: token_val,
          };

          const data_updated = {
            username: this.profile.username,
            old_pwd: this.passwordForm.old_pwd,
            new_pwd: this.passwordForm.new_pwd,
          };

          const res = await axios.put(
              "http://localhost:8080/user/updatePwd",
              data_updated,
              { headers }
          );

          if (res.data.code === 1) {
            this.$message.success("密码修改成功");
            this.passwordDialogVisible = false;
            // 清理下重置表单的状态
            this.passwordForm = {
              old_pwd: "",
              new_pwd: "",
              re_pwd: "",
            };
          } else {
            this.$message.error(res.data.msg || "密码修改失败");
          }
        } else {
          this.$message.error("表单验证失败");
        }
      } catch (ex) {
        console.error("密码修改坏掉啦：", ex);
        if (ex.response?.status === 401) {
          this.$message.error("登录已过期，请重新登录");
          this.$router.push("/login");
        } else {
          const err_tip = `密码修改失败，状态码: ${ex.response?.status}，错误信息: ${ex.response?.data?.msg || "未知错误"}`;
          this.$message.error(err_tip);
        }
      } finally {
        this.busy_loading = false;
      }
    },

    // 抹除本地所有的用户 Session 数据，回归初始态
    clean_user_session() {
      this.clearUserData();
      localStorage.removeItem('Authorization');
      localStorage.removeItem('uid');
      this.$message.success('已退出登录');
      this.$router.push('/login');
    },

    // 点击右上角退出动作
    action_logout() {
      this.$confirm('确定要退出登录吗?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: 'cancel',
        type: 'warning'
      }).then(() => {
        this.clean_user_session();
      }).catch(() => {});
    },

    // 快捷拉取 header 内的 JWT Token 串
    fetch_auth_token() {
      return localStorage.getItem('Authorization');
    }
  },
};
</script>

<style lang="less" scoped>
@keyframes pulse-dot {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(0.8); }
}

.home-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: var(--bg-base);
}

.top-bar {
  background: rgba(13, 17, 23, 0.96);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-bottom: 1px solid var(--border-subtle);
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.3);
  position: relative;
  z-index: 200;
  flex-shrink: 0;
}

.nav-bar {
  background: rgba(16, 20, 28, 0.98);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--border-subtle);
  box-shadow: 0 2px 16px rgba(0, 0, 0, 0.3);
  position: relative;
  z-index: 150;
  flex-shrink: 0;

  &::after {
    content: '';
    position: absolute;
    bottom: 0;
    left: 5%;
    width: 90%;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--accent-primary), transparent);
    opacity: 0.35;
  }
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.logo-icon {
  font-size: 26px;
  color: var(--accent-primary);
  filter: drop-shadow(0 0 8px rgba(0, 212, 255, 0.6));
  line-height: 1;
}

.header-title {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.title-main {
  font-size: 19px;
  font-weight: 700;
  color: #ffffff;
  letter-spacing: 1px;
  line-height: 1.2;
}

.title-sub {
  font-size: 10px;
  color: var(--text-muted);
  letter-spacing: 2px;
  font-weight: 400;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-info {
  position: relative;
  cursor: pointer;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--accent-primary);
  box-shadow: 0 0 10px rgba(0, 212, 255, 0.35);
  display: block;
}

.online-dot {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 9px;
  height: 9px;
  background: #22c55e;
  border-radius: 50%;
  border: 2px solid var(--bg-base);
  box-shadow: 0 0 6px rgba(34, 197, 94, 0.6);
  animation: pulse-dot 2s ease-in-out infinite;
}

.logout-btn {
  background: var(--bg-overlay) !important;
  border: none !important;
  color: var(--text-primary) !important;
  border-radius: var(--radius-sm) !important;
  font-size: 13px !important;
  height: 32px !important;
  padding: 0 16px !important;
  transition: all 0.3s ease !important;

  &:hover {
    background: #e11d48 !important;
    color: #ffffff !important;
  }
}

.el-main {
  background-color: var(--bg-base);
  padding: 20px 24px;
  overflow-y: auto;
  flex: 1;
  display: flex;
  flex-direction: column;

  > .container,
  > div {
    flex: 1;
    width: 100%;
  }
}
</style>