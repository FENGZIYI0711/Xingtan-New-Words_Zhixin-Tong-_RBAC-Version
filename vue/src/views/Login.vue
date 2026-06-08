<template>
  <div class="login-wrapper">
    <canvas id="starCanvas"></canvas>
    <div class="login-box">
      <div style="text-align: center; margin-bottom: 20px;">
        <div class="logo-container">
          <img src="@/assets/logo.png" class="logo-img" alt="logo">
        </div>
      </div>
      <div class="login-title">欢迎登录杏坛新语智课交流厅</div>
      <div class="login-form">
        <el-form :model="admin">
          <el-form-item>
            <el-input v-model="admin.studentId" prefix-icon="el-icon-postcard" placeholder="请输入学号/工号"></el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="admin.password" :type="passwordVisible ? 'text' : 'password'" prefix-icon="el-icon-lock" placeholder="请输入密码">
              <i slot="suffix" class="el-input__icon fa" :class="passwordVisible ? 'fa-eye-slash' : 'fa-eye'" @click="passwordVisible = !passwordVisible" style="font-size: 16px; cursor: pointer; height: 100%; display: flex; align-items: center; justify-content: center;"></i>
            </el-input>
          </el-form-item>
          <el-form-item>
            <div style="display: flex; grid-gap: 10px; align-items: center">
              <el-input v-model="admin.verCode" prefix-icon="el-icon-key" style="flex: 1;" placeholder="请输入验证码"></el-input>
              <img :src="captchaUrl" @click="clickImg" style="height: 50px; border-radius: 4px; cursor: pointer;" />
            </div>
          </el-form-item>
          <el-form-item>
            <el-button style="width: 100%; margin-top: 10px; font-size: 16px;" type="primary" @click="login">登 录</el-button>
          </el-form-item>
          <div style="display: flex; justify-content: center; align-items: center; margin-top: 20px; position: relative;">
            <div>
              <span style="font-size: 14px; color: #DEB887;">未有账号？</span>
              <a href="javascript:void(0)" style="text-decoration: none; font-size: 14px; color: #409EFF; margin-left: 5px;" @click="navRegister">点击注册</a>
            </div>
            <div style="position: absolute; right: 0;">
              <a href="javascript:void(0)" style="text-decoration: none; font-size: 14px; color: #909399;" @click="navForgot">忘记密码？</a>
            </div>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "Login",
  data() {
    return {
      admin: {
        studentId: '',
        password: '',
        verCode: ''
      },
      captchaUrl: "",
      key: "",
      passwordVisible: false
    };
  },
  created() {
    this.generateCaptcha(); // 使用函数生成验证码
  },
  mounted() {
    this.initStars();
  },
  beforeDestroy() {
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

    // 防止验证码 URL 篡改
    generateCaptcha() {
      this.key = Date.now() + Math.random(); // 使用时间戳和随机数确保 key 独特性
      this.captchaUrl = `/api/captcha?key=${encodeURIComponent(this.key)}`;
    },
    login() {
      // 对用户输入进行基本验证（前端防护）
      if (!this.admin.studentId || !this.admin.password || !this.admin.verCode) {
        this.$message.error('请输入完整的登录信息');
        return;
      }

      request.post(`/user/login?key=${this.key}`, this.admin).then(res => {
        if (res.code === '0') {
          this.$message.success('登录成功');
          localStorage.setItem("user", JSON.stringify(res.data));
          this.$router.push("/");
        } else {
          this.$message.error(res.msg);
          this.generateCaptcha(); // 更换验证码
        }
      }).catch(error => {
        this.$message.error('登录失败，请重试');
        this.generateCaptcha(); // 更换验证码
      });
    },
    clickImg() {
      this.generateCaptcha(); // 点击验证码时重新生成验证码
    },
    navRegister() {
      this.$router.push("/register");
    },
    navForgot() {
      this.$router.push("/forgot");
    }
  }
};
</script>

<style scoped>
.login-wrapper {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: url('~@/assets/login.jpg') no-repeat center center;
  background-size: cover;
  position: relative;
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

.login-box {
  width: 450px;
  padding: 40px;
  /* 改回浅色半透明背景，不再黑乎乎 */
  background: rgba(255, 255, 255, 0.15);
  border-radius: 10px;
  box-shadow: 0 0 20px rgba(0, 0, 0, 0.1);
  z-index: 1;
  backdrop-filter: blur(10px); /* 加强磨砂感 */
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.login-title {
  text-align: center;
  font-size: 28px;
  font-weight: bold;
  color: #fff;
  margin-bottom: 30px;
  text-shadow: 0 2px 4px rgba(0,0,0,0.3);
}

.logo-container {
  width: 100px;
  height: 100px;
  margin: 0 auto;
  display: flex;
  justify-content: center;
  align-items: center;
}

.logo-img {
  width: 100%;
  height: 100%;
  border-radius: 20px;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.2);
  transition: all 0.3s ease;
}

.logo-img:hover {
  transform: translateY(-2px) scale(1.05);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.3);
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


