<template>
  <div class="register-wrapper">
    <canvas id="starCanvas"></canvas>
    <div class="register-box">
      <div class="register-title">欢迎您注册</div>
      <div class="register-form">
        <el-form :model="admin" :rules="rules" ref="registerForm">
          <el-form-item prop="name">
            <el-input
                v-model="admin.name"
                prefix-icon="el-icon-user"
                placeholder="请输入用户名（2-20个字符）"
                maxlength="20"
                show-word-limit
            ></el-input>
          </el-form-item>

          <el-form-item prop="password" :style="{ marginBottom: admin.password ? '10px' : '' }">
            <el-input
                v-model="admin.password"
                :type="passwordVisible ? 'text' : 'password'"
                prefix-icon="el-icon-lock"
                placeholder="请输入密码（至少6位）"
                @input="checkPasswordStrength"
            >
              <i slot="suffix" class="el-input__icon fa" :class="passwordVisible ? 'fa-eye-slash' : 'fa-eye'" @click="passwordVisible = !passwordVisible" style="font-size: 16px; cursor: pointer; height: 100%; display: flex; align-items: center; justify-content: center;"></i>
            </el-input>
            <!-- 密码强度显示 -->
            <div v-if="admin.password" style="margin-top: 0px;">
              <el-progress
                  :percentage="passwordStrength"
                  :color="passwordColor"
                  :stroke-width="6"
                  :show-text="false"
              ></el-progress>
              <div style="text-align: left; font-size: 12px; margin-top: 0px;" :style="{color: passwordColor}">
                {{ passwordStrengthMessage }}
              </div>
            </div>
          </el-form-item>

          <el-form-item prop="confirmPassword">
            <el-input
                v-model="admin.confirmPassword"
                :type="confirmPasswordVisible ? 'text' : 'password'"
                prefix-icon="el-icon-lock"
                placeholder="请再次输入密码"
            >
              <i slot="suffix" class="el-input__icon fa" :class="confirmPasswordVisible ? 'fa-eye-slash' : 'fa-eye'" @click="confirmPasswordVisible = !confirmPasswordVisible" style="font-size: 16px; cursor: pointer; height: 100%; display: flex; align-items: center; justify-content: center;"></i>
            </el-input>
          </el-form-item>

          <el-form-item prop="studentId">
            <el-input
                v-model="admin.studentId"
                prefix-icon="el-icon-postcard"
                placeholder="请输入学号/工号"
            ></el-input>
          </el-form-item>

          <el-form-item prop="email">
            <el-input
                v-model="admin.email"
                prefix-icon="el-icon-message"
                placeholder="请输入邮箱"
            ></el-input>
          </el-form-item>

          <el-form-item prop="code">
            <div style="display: flex; grid-gap: 10px;">
              <el-input
                  prefix-icon="el-icon-key"
                  v-model="admin.code"
                  placeholder="请输入验证码"
                  maxlength="6"
                  style="flex: 1;"
              ></el-input>
              <el-button
                  @click="sendEmailCode"
                  :disabled="countdown > 0 || !admin.email"
                  type="primary"
                  plain
                  style="width: 120px;"
              >
                {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item prop="role">
            <el-select v-model="admin.role" placeholder="请选择角色" style="width: 100%">
              <el-option label="教师" value="TEACHER"></el-option>
              <el-option label="学生" value="STUDENT"></el-option>
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button
                style="width: 100%; margin-top: 10px; font-size: 16px;"
                type="primary"
                @click="register()"
                :loading="submitting"
            >
              {{ submitting ? '注册中...' : '立即注册' }}
            </el-button>
          </el-form-item>

          <div style="text-align: center; margin-top: 20px;">
            <span style="font-size: 14px; color: #DEB887;">已有账号？</span>
            <a href="javascript:void(0)" style="text-decoration: none; font-size: 14px; color: #409EFF; margin-left: 5px;" @click="navLogin">点击登录</a>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script>
// 引入第三方库 dompurify 用于清理HTML内容（如输入的富文本）
import DOMPurify from 'dompurify';
import request from "@/utils/request";

export default {
  name: "Register",
  data() {
    // 自定义验证规则：验证两次密码是否一致
    const validateConfirmPassword = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('请再次输入密码'));
      } else if (value !== this.admin.password) {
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
      admin: {
        name: '',
        password: '',
        confirmPassword: '',
        studentId: '',
        email: '',
        code: '',
        role: ''
      },
      // 表单验证规则
      rules: {
        name: [
          { required: true, message: '请输入用户名', trigger: 'blur' },
          { min: 2, max: 20, message: '用户名长度在 2 到 20 个字符', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
          { min: 6, message: '密码长度至少为 6 位', trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, validator: validateConfirmPassword, trigger: 'blur' }
        ],
        studentId: [
          { required: true, message: '请输入学号/工号', trigger: 'blur' }
        ],
        email: [
          { required: true, validator: validateEmail, trigger: 'blur' }
        ],
        code: [
          { required: true, message: '请输入验证码', trigger: 'blur' },
          { min: 4, max: 6, message: '验证码长度为 4-6 位', trigger: 'blur' }
        ],
        role: [
          { required: true, message: '请选择角色', trigger: 'change' }
        ]
      },
      countdown: 0, // 验证码倒计时
      timer: null, // 定时器
      submitting: false, // 提交状态
      passwordStrength: 0, // 密码强度值
      passwordStrengthMessage: '', // 密码强度提示信息
      passwordColor: '#909399', // 密码强度颜色
      passwordVisible: false,
      confirmPasswordVisible: false
    };
  },
  mounted() {
    this.initStars();
  },
  beforeDestroy() {
    // 清除定时器
    if (this.timer) {
      clearInterval(this.timer);
    }
    if (this.animationFrame) {
      cancelAnimationFrame(this.animationFrame);
    }
  },
  methods: {
    // 初始化星空背景
    initStars() {
      const canvas = document.getElementById('starCanvas');
      if (!canvas) return;
      
      const ctx = canvas.getContext('2d');
      let width = window.innerWidth;
      let height = window.innerHeight;
      
      // 适配高清屏
      const dpr = window.devicePixelRatio || 1;
      canvas.width = width * dpr;
      canvas.height = height * dpr;
      canvas.style.width = width + 'px';
      canvas.style.height = height + 'px';
      ctx.scale(dpr, dpr);

      const stars = [];
      const starCount = 200; // 增加星星数量
      const meteors = []; // 流星数组

      // 初始化星星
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
        
        // 绘制星星
        stars.forEach(star => {
          ctx.beginPath();
          ctx.fillStyle = `rgba(255, 255, 255, ${star.opacity})`;
          ctx.arc(star.x, star.y, star.r, 0, Math.PI * 2);
          ctx.fill();

          // 移动星星
          star.y -= star.speed * 0.5; // 向上漂浮
          star.x -= star.speed * 0.1; // 轻微向左

          // 闪烁效果
          star.opacity += (Math.random() - 0.5) * 0.05; // 减缓闪烁速度
          if (star.opacity < 0.1) star.opacity = 0.1;
          if (star.opacity > 1) star.opacity = 1;

          // 边界检查，循环利用
          if (star.y < 0) star.y = height;
          if (star.x < 0) star.x = width;
        });

        // 随机生成流星
        if (Math.random() < 0.03 && meteors.length < 5) { // 增加流星频率和数量
          meteors.push({
            x: Math.random() * width + 200, // 初始位置偏右
            y: Math.random() * height * 0.5 - 100, // 初始位置偏上
            vx: -6 - Math.random() * 4, // 增加速度
            vy: 3 + Math.random() * 3,  // 增加速度
            len: 150 + Math.random() * 200, // 增加尾巴长度
            opacity: 1,
            color: '255, 230, 150' // 暖黄色
          });
        }

        // 绘制流星
        meteors.forEach((meteor, index) => {
          // 头部 - 发光的圆点
          ctx.beginPath();
          ctx.fillStyle = `rgba(${meteor.color}, ${meteor.opacity})`;
          ctx.arc(meteor.x, meteor.y, 2.5, 0, Math.PI * 2);
          ctx.fill();
          
          // 尾巴 - 渐变线条
          const gradient = ctx.createLinearGradient(meteor.x, meteor.y, meteor.x + meteor.len, meteor.y - meteor.len);
          gradient.addColorStop(0, `rgba(${meteor.color}, ${meteor.opacity * 0.8})`);
          gradient.addColorStop(1, `rgba(${meteor.color}, 0)`);

          ctx.beginPath();
          ctx.strokeStyle = gradient;
          ctx.lineWidth = 2;
          ctx.lineCap = 'round';
          ctx.moveTo(meteor.x, meteor.y);
          ctx.lineTo(meteor.x + meteor.len, meteor.y - meteor.len);
          ctx.stroke();

          // 移动流星
          meteor.x += meteor.vx;
          meteor.y += meteor.vy;
          meteor.opacity -= 0.01;

          // 移除消失的流星
          if (meteor.opacity <= 0) {
            meteors.splice(index, 1);
          }
        });

        this.animationFrame = requestAnimationFrame(animate);
      };

      animate();

      // 监听窗口大小变化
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

    // 检查密码强度
    checkPasswordStrength(password) {
      if (!password) {
        this.passwordStrength = 0;
        this.passwordStrengthMessage = '';
        this.passwordColor = '#909399';
        return;
      }

      const regExpWeak = /^(?=.*[a-z])(?=.*\d).{6,}$/; // 最低6位，包含字母和数字
      const regExpMedium = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/; // 最低8位，包含大小写字母和数字
      const regExpStrong = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[!@#$%^&*()_+]).{10,}$/; // 最低10位，包含符号

      if (regExpStrong.test(password)) {
        this.passwordStrength = 100;
        this.passwordStrengthMessage = '密码强度：强（包含大小写字母、数字和特殊符号）';
        this.passwordColor = '#3a5ac2';
      } else if (regExpMedium.test(password)) {
        this.passwordStrength = 70;
        this.passwordStrengthMessage = '密码强度：中（建议添加特殊符号）';
        this.passwordColor = '#E6A23C';
      } else if (regExpWeak.test(password)) {
        this.passwordStrength = 40;
        this.passwordStrengthMessage = '密码强度：弱（建议使用大小写字母组合）';
        this.passwordColor = '#F56C6C';
      } else {
        this.passwordStrength = 20;
        this.passwordStrengthMessage = '密码强度：非常弱（至少6位，包含字母和数字）';
        this.passwordColor = '#F56C6C';
      }

      // 触发确认密码的验证
      if (this.admin.confirmPassword) {
        this.$refs.registerForm.validateField('confirmPassword');
      }
    },

    // 发送验证码
    sendEmailCode() {
      // 先验证邮箱格式
      this.$refs.registerForm.validateField('email', (valid) => {
        if (valid) {
          return;
        }

        // 开始倒计时
        this.countdown = 60;
        this.timer = setInterval(() => {
          this.countdown--;
          if (this.countdown <= 0) {
            clearInterval(this.timer);
          }
        }, 1000);

        // 发送验证码请求
        request.get('/user/sendEmailCode/' + DOMPurify.sanitize(this.admin.email)).then(res => {
          if (res.code === '0') {
            this.$message.success('验证码发送成功，请查收邮箱');
            } else {
            this.$message.error(res.msg);
            // 如果发送失败，重置倒计时
            this.countdown = 0;
            clearInterval(this.timer);
            }
        }).catch(() => {
          this.$message.error('验证码发送失败，请稍后重试');
          // 如果发送失败，重置倒计时
          this.countdown = 0;
          clearInterval(this.timer);
        });
      });
    },

    // 注册
    register() {
      // 表单验证
      this.$refs.registerForm.validate((valid) => {
        if (!valid) {
          this.$message.warning('请填写完整信息');
          return false;
        }

        this.submitting = true;

        const sanitizedAdmin = {
          name: DOMPurify.sanitize(this.admin.name),
          password: DOMPurify.sanitize(this.admin.password),
          studentId: DOMPurify.sanitize(this.admin.studentId),
          email: DOMPurify.sanitize(this.admin.email),
          code: DOMPurify.sanitize(this.admin.code),
          role: DOMPurify.sanitize(this.admin.role),
        };

        request.post("/user/emailRegister", sanitizedAdmin).then(res => {
          this.submitting = false;
          if (res.code === '0') {
            this.$message({
              message: '注册成功，即将跳转到登录页面',
              type: 'success'
            });
            // 延迟跳转，让用户看到成功提示
            setTimeout(() => {
              this.$router.push("/login");
            }, 1500);
          } else {
            this.$message({
              message: res.msg,
              type: 'error'
            });
          }
        }).catch(() => {
          this.submitting = false;
          this.$message.error('注册失败，请稍后重试');
        });
      });
    },

    // 跳转到登录页面
    navLogin() {
      this.$router.push("/login");
    }
  }
};
</script>

<style scoped>
.register-wrapper {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  overflow: hidden;
}

.register-wrapper::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: url('~@/assets/yunhai.jpg') no-repeat center center;
  background-size: cover;
  transform: scale(1.2); /* 进一步放大以彻底隐藏边缘水印 */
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

.register-box {
  width: 450px;
  padding: 40px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  box-shadow: 0 0 20px rgba(255, 230, 150, 0.2);
  z-index: 1;
  backdrop-filter: blur(5px);
  border: 1px solid rgba(255, 230, 150, 0.3);
}

.register-title {
  text-align: center;
  font-size: 28px;
  font-weight: bold;
  color: #01579b; /* 改为深海蓝，既清晰又比黑色更有质感 */
  margin-bottom: 30px;
  text-shadow: 0 1px 3px rgba(255, 255, 255, 0.9); /* 增强白色光晕，确保在云海背景上凸显 */
}

/* 优化输入框样式：半透明白色背景，既清晰又不突兀 */
::v-deep .el-input__inner {
  height: 50px;
  line-height: 50px;
  background-color: rgba(255, 255, 255, 0.7); /* 70%不透明度的白色 */
  border: 1px solid rgba(255, 255, 255, 0.5);
  color: #333; /* 深色文字，保证清晰度 */
  transition: all 0.3s;
  font-weight: 500;
}

::v-deep .el-input__inner:focus {
  border-color: #ffffff; /* 聚焦时纯白边框 */
  background-color: #ffffff; /* 聚焦时变纯白 */
  box-shadow: 0 0 15px rgba(255, 255, 255, 0.5); /* 白色柔光阴影 */
}

::v-deep .el-input__inner::placeholder {
  color: #777; /* 深灰色提示文字 */
  font-weight: normal;
}

/* 优化按钮样式 */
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