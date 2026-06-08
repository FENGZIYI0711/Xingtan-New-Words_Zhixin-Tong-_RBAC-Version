<template>
  <div class="share-page">
    <div class="share-panel" v-loading="loading">
      <div class="brand">杏坛新语智课交流厅</div>
      <div class="title">{{ info.resourceName || '文件分享' }}</div>
      <div class="meta">
        <span>过期时间：{{ info.expireAt || '长期有效' }}</span>
        <span>下载次数：{{ info.downloadCount || 0 }} / {{ info.maxDownloads || '不限' }}</span>
        <span>匿名访问：{{ info.allowAnonymous ? '允许' : '需要登录' }}</span>
      </div>

      <el-alert
          v-if="!info.available && !loading"
          title="分享链接当前不可用"
          type="warning"
          :closable="false"
          show-icon>
      </el-alert>

      <el-form class="download-form" label-width="80px">
        <el-form-item v-if="info.needAccessCode" label="提取码">
          <el-input v-model="accessCode" maxlength="32" placeholder="请输入提取码"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-download" :disabled="!info.available" @click="download">下载文件</el-button>
          <el-button v-if="!info.allowAnonymous && !user.token" @click="$router.push('/login')">去登录</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import config from "@/config";

export default {
  name: "ShareDownload",
  data() {
    return {
      config,
      user: localStorage.getItem("user") ? JSON.parse(localStorage.getItem("user")) : {},
      info: {},
      accessCode: '',
      loading: false
    }
  },
  created() {
    this.loadInfo();
  },
  methods: {
    loadInfo() {
      this.loading = true;
      request.get('/share/' + this.$route.params.token + '/info').then(res => {
        this.loading = false;
        if (res.code === '0') {
          this.info = res.data || {};
        } else {
          this.$message.error(res.msg);
        }
      }).catch(() => {
        this.loading = false;
        this.$message.error('分享链接加载失败');
      });
    },
    download() {
      if (this.info.needAccessCode && !this.accessCode) {
        return this.$message.warning('请输入提取码');
      }
      if (!this.info.allowAnonymous && !this.user.token) {
        return this.$message.warning('该分享需要登录后访问');
      }
      const params = [];
      if (this.accessCode) params.push('code=' + encodeURIComponent(this.accessCode));
      if (this.user.token) params.push('token=' + encodeURIComponent(this.user.token));
      const query = params.length ? '?' + params.join('&') : '';
      window.open(config.baseUrl + '/share/' + this.$route.params.token + '/download' + query);
      setTimeout(() => this.loadInfo(), 800);
    }
  }
}
</script>

<style scoped>
.share-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: #f6f8fb;
}
.share-panel {
  width: min(680px, 100%);
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 28px;
  box-shadow: 0 12px 28px rgba(31, 41, 55, 0.08);
}
.brand {
  color: #8b4513;
  font-weight: 600;
  margin-bottom: 10px;
}
.title {
  color: #1f2937;
  font-size: 24px;
  font-weight: 700;
  word-break: break-word;
}
.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 18px;
  color: #6b7280;
  margin: 14px 0 22px;
}
.download-form {
  margin-top: 20px;
}
</style>
