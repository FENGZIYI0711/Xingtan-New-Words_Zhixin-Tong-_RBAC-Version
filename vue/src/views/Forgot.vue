<template>
  <div class="forgot-wrapper">
    <canvas id="starCanvas"></canvas>
    <div class="forgot-box">
      <div class="forgot-title">找回密码</div>
      <div class="forgot-form">
        <el-form :model="user" :rules="rules" ref="forgotForm">
          <el-form-item prop="email">
            <el-input
                v-model="user.email"
                prefix-icon="el-icon-message"
                placeholder="请输入注册邮箱"
            ></el-input>
          </el-form-item>

          <el-form-item prop="code">
            <div style="display: flex; grid-gap: 10px;">
              <el-input
                  prefix-icon="el-icon-key"
                  v-model="user.code"
                  placeholder="请输入验证码"
                  maxlength="6"
                  style="flex: 1;"
              ></el-input>
              <el-button
                  @click="sendEmailCode"
                  :disabled="countdown > 0 || !user.email"
                  type="primary"
                  plain
                  style="width: 120px;"
              >
                {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item prop="newPassword">
            <el-input
                v-model="user.newPassword"
                :type="passwordVisible ? 'text' : 'password'"
                prefix-icon="el-icon-lock"
                placeholder="请输入新密码（至少6位）"
            >
              <i slot="suffix" class="el-input__icon fa" :class="passwordVisible ? 'fa-eye-slash' : 'fa-eye'" @click="passwordVisible = !passwordVisible" style="font-size: 16px; cursor: pointer; height: 100%; display: flex; align-items: center; justify-content: center;"></i>
            </el-input>
          </el-form-item>

          <el-form-item prop="confirmPassword">
            <el-input
                v-model="user.confirmPassword"
                :type="confirmPasswordVisible ? 'text' : 'password'"
                prefix-icon="el-icon-lock"
                placeholder="请再次输入新密码"
            >
              <i slot="suffix" class="el-input__icon fa" :class="confirmPasswordVisible ? 'fa-eye-slash' : 'fa-eye'" @click="confirmPasswordVisible = !confirmPasswordVisible" style="font-size: 16px; cursor: pointer; height: 100%; display: flex; align-items: center; justify-content: center;"></i>
            </el-input>
          </el-form-item>

          <el-form-item>
            <el-button
                style="width: 100%; margin-top: 10px; font-size: 16px;"
                type="primary"
                @click="resetPassword()"
                :loading="submitting"
            >
              {{ submitting ? '提交中...' : '重置密码' }}
            </el-button>
          </el-form-item>

          <div style="text-align: center; margin-top: 20px;">
            <a href="javascript:void(0)" style="text-decoration: none; font-size: 14px; color: #409EFF;" @click="navLogin">返回登录</a>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "Forgot",
  data() {
    // 自定义验证规则：验证两次密码是否一致
    const validateConfirmPassword = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('请再次输入密码'));
      } else if (value !== this.user.newPassword) {
        callback(new Error('两次输入的密码不一致'));
      } else {
        callback();
      }
    };

    // 自定义验证规则：验证邮箱格式
    const validateEmail = (rule, value, callback) => {
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (value === '') {
        callback(new Error('请输入邮箱'));
      } else if (!emailRegex.test(value)) {
        callback(new Error('请输入正确的邮箱格式'));
      } else {
        callback();
      }
    };

    return {
      user: {
        email: '',
        code: '',
        newPassword: '',
        confirmPassword: ''
      },
      rules: {
        email: [
          { required: true, validator: validateEmail, trigger: 'blur' }
        ],
        code: [
          { required: true, message: '请输入验证码', trigger: 'blur' },
          { min: 4, max: 6, message: '验证码长度为 4-6 位', trigger: 'blur' }
        ],
        newPassword: [
          { required: true, message: '请输入新密码', trigger: 'blur' },
          { min: 6, message: '密码长度至少为 6 位', trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, validator: validateConfirmPassword, trigger: 'blur' }
        ]
      },
      countdown: 0,
      timer: null,
      submitting: false,
      passwordVisible: false,
      confirmPasswordVisible: false
    };
  },
  mounted() {
    this.initStars();
  },
  beforeDestroy() {
    if (this.timer) {
      clearInterval(this.timer);
    }
    if (this.animationFrame) {
      cancelAnimationFrame(this.animationFrame);
    }
  },
  methods: {
    initStars() {
      const canvas = document.getElementById('starCanvas');
      if (!canvas) return;
      
      const ctx = canvas.getContext('2d');
      let width = window.innerWidth;
      let height = window.innerHeight;
      
      const dpr = window.devicePixelRatio || 1;
      canvas.width = width * dpr;
      canvas.height = height * dpr;
      canvas.style.width = width + 'px';
      canvas.style.height = height + 'px';
      ctx.scale(dpr, dpr);

      const stars = [];
      const starCount = 200;

      for (let i = 0; i < starCount; i++) {
        stars.push({
          x: Math.random() * width,
          y: Math.random() * height,
          r: Math.random() * 1.5,
          speed: Math.random() * 0.5 + 0.2,
          opacity: Math.random()
        });
      }

      const animate = () => {
        ctx.clearRect(0, 0, width, height);
        
        stars.forEach(star => {
          ctx.beginPath();
          ctx.fillStyle = `rgba(255, 255, 255, ${star.opacity})`;
          ctx.arc(star.x, star.y, star.r, 0, Math.PI * 2);
          ctx.fill();

          star.y -= star.speed * 0.5;
          star.x -= star.speed * 0.1;

          star.opacity += (Math.random() - 0.5) * 0.05;
          if (star.opacity < 0.1) star.opacity = 0.1;
          if (star.opacity > 1) star.opacity = 1;

          if (star.y < 0) star.y = height;
          if (star.x < 0) star.x = width;
        });

        this.animationFrame = requestAnimationFrame(animate);
      };

      animate();

      window.addEventListener('resize', () => {
        width = window.innerWidth;
        height = window.innerHeight;
        canvas.width = width * dpr;
        canvas.height = height * dpr;
        canvas.style.width = width + 'px';
        canvas.style.height = height + 'px';
        ctx.scale(dpr, dpr);
      });
    },
    sendEmailCode() {
      this.$refs.forgotForm.validateField('email', (valid) => {
        if (valid) {
          return;
        }
        this.countdown = 60;
        this.timer = setInterval(() => {
          this.countdown--;
          if (this.countdown <= 0) {
            clearInterval(this.timer);
          }
        }, 1000);

        request.get('/user/sendEmailCode/' + this.user.email).then(res => {
          if (res.code === '0') {
            this.$message.success('验证码发送成功，请查收邮箱');
          } else {
            this.$message.error(res.msg);
            this.countdown = 0;
            clearInterval(this.timer);
          }
        }).catch(() => {
          this.$message.error('验证码发送失败，请稍后重试');
          this.countdown = 0;
          clearInterval(this.timer);
        });
      });
    },
    resetPassword() {
      this.$refs.forgotForm.validate((valid) => {
        if (!valid) {
          this.$message.warning('请填写完整信息');
          return false;
        }

        this.submitting = true;
        request.post("/user/resetPassword", this.user).then(res => {
          this.submitting = false;
          if (res.code === '0') {
            this.$message.success('密码重置成功，请重新登录');
            setTimeout(() => {
              this.$router.push("/login");
            }, 1500);
          } else {
            this.$message.error(res.msg);
          }
        }).catch(() => {
          this.submitting = false;
          this.$message.error('重置失败，请稍后重试');
        });
      });
    },
    navLogin() {
      this.$router.push("/login");
    }
  }
};
</script>

<style scoped>
.forgot-wrapper {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  overflow: hidden;
}

.forgot-wrapper::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: url('~@/assets/yunhai.jpg') no-repeat center center;
  background-size: cover;
  transform: scale(1.2);
  z-index: -1;
}

#starCanvas {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 0;
  pointer-events: none;
}

.forgot-box {
  width: 450px;
  padding: 40px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  box-shadow: 0 0 20px rgba(255, 230, 150, 0.2);
  z-index: 1;
  backdrop-filter: blur(5px);
  border: 1px solid rgba(255, 230, 150, 0.3);
}

.forgot-title {
  text-align: center;
  font-size: 28px;
  font-weight: bold;
  color: #01579b;
  margin-bottom: 30px;
  text-shadow: 0 1px 3px rgba(255, 255, 255, 0.9);
}

::v-deep .el-input__inner {
  height: 50px;
  line-height: 50px;
  background-color: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.5);
  color: #333;
  transition: all 0.3s;
  font-weight: 500;
}

::v-deep .el-input__inner:focus {
  border-color: #ffffff;
  background-color: #ffffff;
  box-shadow: 0 0 15px rgba(255, 255, 255, 0.5);
}

::v-deep .el-input__inner::placeholder {
  color: #777;
  font-weight: normal;
}

::v-deep .el-button--primary {
  background-color: #409EFF;
  border-color: #409EFF;
}

::v-deep .el-button--primary:hover {
  background-color: #66b1ff;
  border-color: #66b1ff;
}

::v-deep .el-button--primary.is-disabled {
  background-color: #a0cfff;
  border-color: #a0cfff;
}
</style>
