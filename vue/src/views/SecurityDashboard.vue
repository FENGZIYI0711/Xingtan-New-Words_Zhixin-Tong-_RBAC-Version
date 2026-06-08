<template>
  <div class="dashboard-page">
    <div class="page-head">
      <div>
        <div class="title">安全管理仪表盘</div>
        <div class="subtitle">集中查看 RBAC 文件系统的资源规模、访问态势、拒绝记录和角色权限分布</div>
      </div>
      <div class="head-actions">
        <div class="live-pill">
          <span class="live-dot"></span>
          <span>自动刷新</span>
          <span v-if="lastRefreshAt"> · {{ lastRefreshAt }}</span>
        </div>
        <el-button icon="el-icon-refresh" type="primary" @click="load(false)">刷新</el-button>
      </div>
    </div>

    <div class="metric-grid" v-loading="loading">
      <div v-for="item in metrics" :key="item.label" class="metric-card" :class="[item.tone, { changed: item.changed }]">
        <div class="metric-icon">
          <i :class="item.icon"></i>
        </div>
        <div class="metric-body">
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
          <div class="metric-note">{{ item.note }}</div>
        </div>
      </div>
    </div>

    <div class="insight-band">
      <div class="insight-item">
        <div class="insight-label">今日拒绝</div>
        <div class="insight-value danger">{{ displayOverview.todayDeniedVisits || 0 }}</div>
      </div>
      <div class="insight-item">
        <div class="insight-label">总权限项</div>
        <div class="insight-value">{{ displayOverview.permissionTotal || 0 }}</div>
      </div>
      <div class="insight-item wide">
        <div class="insight-label">安全状态</div>
        <div class="status-line">
          <span class="status-dot" :class="riskTone"></span>
          <span>{{ riskText }}</span>
        </div>
      </div>
    </div>

    <div class="content-grid">
      <section class="panel audit-panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">最近审计记录</div>
            <div class="panel-subtitle">展示最近 8 条文件访问、分享、删除和权限变更事件</div>
          </div>
          <el-button type="text" @click="$router.push('/fileAudit')">查看全部</el-button>
        </div>

        <el-table :data="recentAudits" size="mini" class="audit-table" empty-text="暂无审计记录">
          <el-table-column prop="time" label="时间" width="150"></el-table-column>
          <el-table-column prop="username" label="用户" width="100"></el-table-column>
          <el-table-column prop="action" label="动作" width="150"></el-table-column>
          <el-table-column prop="resourceName" label="资源" min-width="150"></el-table-column>
          <el-table-column label="结果" width="82">
            <template slot-scope="scope">
              <el-tag size="mini" :type="scope.row.allowed ? 'success' : 'danger'">
                {{ scope.row.allowed ? '允许' : '拒绝' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="panel distribution-panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">权限分布图</div>
            <div class="panel-subtitle">每个角色拥有的权限数量占总权限项的比例</div>
          </div>
        </div>

        <div class="distribution-list">
          <div v-for="item in permissionDistribution" :key="roleKey(item)" class="distribution-item">
            <div class="role-row">
              <div>
                <div class="role-name">{{ item.roleName }}</div>
                <div class="role-code">{{ item.roleCode }}</div>
              </div>
              <div class="role-count">{{ item.permissionCount || 0 }} 项</div>
            </div>
            <div class="bar-track">
              <div class="bar-fill" :style="{ width: distributionWidth(item) + '%' }"></div>
            </div>
          </div>
          <div v-if="!permissionDistribution.length" class="empty-state">暂无角色权限数据</div>
        </div>
      </section>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "SecurityDashboard",
  data() {
    return {
      loading: false,
      overview: {
        fileTotal: 0,
        userTotal: 0,
        roleTotal: 0,
        todayVisits: 0,
        deniedVisits: 0,
        todayDeniedVisits: 0,
        permissionTotal: 0,
        recentAudits: [],
        permissionDistribution: []
      },
      displayOverview: {
        fileTotal: 0,
        userTotal: 0,
        roleTotal: 0,
        todayVisits: 0,
        deniedVisits: 0,
        todayDeniedVisits: 0,
        permissionTotal: 0
      },
      changedKeys: {},
      animationFrames: {},
      changeTimers: {},
      refreshTimer: null,
      lastRefreshAt: '',
      chartReady: false
    }
  },
  computed: {
    metrics() {
      return [
        { key: 'fileTotal', label: '文件总数', value: this.displayOverview.fileTotal || 0, note: '当前未删除文件', icon: 'el-icon-document', tone: 'blue', changed: this.changedKeys.fileTotal },
        { key: 'userTotal', label: '用户总数', value: this.displayOverview.userTotal || 0, note: '平台注册用户', icon: 'el-icon-user', tone: 'green', changed: this.changedKeys.userTotal },
        { key: 'roleTotal', label: '角色数量', value: this.displayOverview.roleTotal || 0, note: '启用中的 RBAC 角色', icon: 'el-icon-key', tone: 'purple', changed: this.changedKeys.roleTotal },
        { key: 'todayVisits', label: '今日访问次数', value: this.displayOverview.todayVisits || 0, note: '今日文件访问审计', icon: 'el-icon-data-line', tone: 'amber', changed: this.changedKeys.todayVisits },
        { key: 'deniedVisits', label: '拒绝访问次数', value: this.displayOverview.deniedVisits || 0, note: '累计拒绝记录', icon: 'el-icon-warning-outline', tone: 'red', changed: this.changedKeys.deniedVisits }
      ];
    },
    recentAudits() {
      return this.overview.recentAudits || [];
    },
    permissionDistribution() {
      return this.overview.permissionDistribution || [];
    },
    riskTone() {
      if ((this.displayOverview.todayDeniedVisits || 0) > 5) return 'danger';
      if ((this.displayOverview.deniedVisits || 0) > 0) return 'warning';
      return 'safe';
    },
    riskText() {
      if ((this.displayOverview.todayDeniedVisits || 0) > 5) return '今日拒绝访问偏多，建议查看审计日志';
      if ((this.displayOverview.deniedVisits || 0) > 0) return '系统已有拒绝访问记录，权限控制正在生效';
      return '暂无拒绝访问记录，当前访问态势平稳';
    }
  },
  created() {
    this.load(false);
  },
  mounted() {
    this.refreshTimer = window.setInterval(() => {
      this.load(true);
    }, 30000);
  },
  beforeDestroy() {
    if (this.refreshTimer) window.clearInterval(this.refreshTimer);
    Object.keys(this.animationFrames).forEach(key => {
      window.cancelAnimationFrame(this.animationFrames[key]);
    });
    Object.keys(this.changeTimers).forEach(key => {
      window.clearTimeout(this.changeTimers[key]);
    });
  },
  methods: {
    load(silent) {
      if (silent !== true) this.loading = true;
      request.get('/securityDashboard/overview').then(res => {
        this.loading = false;
        if (res.code === '0') {
          const nextOverview = Object.assign({}, this.overview, res.data || {});
          this.overview = nextOverview;
          this.animateNumbers(nextOverview);
          this.lastRefreshAt = this.formatTime(new Date());
          this.animateBars();
        } else {
          this.$message.error(res.msg);
        }
      }).catch(() => {
        this.loading = false;
        this.$message.error('加载安全仪表盘失败，请确认 RBAC 和审计表已初始化');
      });
    },
    animateNumbers(target) {
      const keys = ['fileTotal', 'userTotal', 'roleTotal', 'todayVisits', 'deniedVisits', 'todayDeniedVisits', 'permissionTotal'];
      keys.forEach(key => {
        const start = Number(this.displayOverview[key] || 0);
        const end = Number(target[key] || 0);
        if (this.animationFrames[key]) {
          window.cancelAnimationFrame(this.animationFrames[key]);
        }
        if (start === end) {
          this.$set(this.displayOverview, key, end);
          return;
        }
        this.markChanged(key);
        const startedAt = Date.now();
        const duration = 850;
        const step = () => {
          const progress = Math.min((Date.now() - startedAt) / duration, 1);
          const eased = 1 - Math.pow(1 - progress, 3);
          const value = Math.round(start + (end - start) * eased);
          this.$set(this.displayOverview, key, value);
          if (progress < 1) {
            this.animationFrames[key] = window.requestAnimationFrame(step);
          } else {
            this.$set(this.displayOverview, key, end);
            this.$delete(this.animationFrames, key);
          }
        };
        this.animationFrames[key] = window.requestAnimationFrame(step);
      });
    },
    animateBars() {
      this.chartReady = false;
      this.$nextTick(() => {
        window.requestAnimationFrame(() => {
          this.chartReady = true;
        });
      });
    },
    markChanged(key) {
      this.$set(this.changedKeys, key, true);
      if (this.changeTimers[key]) window.clearTimeout(this.changeTimers[key]);
      this.changeTimers[key] = window.setTimeout(() => {
        this.$delete(this.changedKeys, key);
        this.$delete(this.changeTimers, key);
      }, 900);
    },
    distributionWidth(item) {
      if (!this.chartReady) return 0;
      const percent = Number(item.percent || 0);
      if (percent <= 0) return 2;
      return Math.min(100, percent);
    },
    roleKey(item) {
      return item.roleId || item.roleCode || item.roleName;
    },
    formatTime(date) {
      const pad = value => String(value).padStart(2, '0');
      return pad(date.getHours()) + ':' + pad(date.getMinutes()) + ':' + pad(date.getSeconds());
    }
  }
}
</script>

<style scoped>
.dashboard-page {
  min-height: 72vh;
  padding: 20px;
  background: linear-gradient(135deg, #ffe4ef 0%, #f4d9ff 42%, #dcecff 100%);
  border-radius: 8px;
}
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.live-pill {
  display: flex;
  align-items: center;
  min-height: 32px;
  padding: 0 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.88);
  color: #344675;
  font-size: 13px;
  font-weight: 600;
  box-shadow: 0 8px 18px rgba(31, 41, 55, 0.06);
}
.live-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 7px;
  background: #35b779;
  box-shadow: 0 0 0 0 rgba(53, 183, 121, 0.45);
  animation: livePulse 1.8s infinite;
}
.title {
  font-size: 24px;
  line-height: 1.2;
  font-weight: 700;
  color: #263238;
}
.subtitle {
  margin-top: 6px;
  color: #6b7280;
}
.metric-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(150px, 1fr));
  gap: 12px;
}
.metric-card {
  position: relative;
  display: flex;
  gap: 12px;
  min-height: 116px;
  padding: 18px 16px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 10px 24px rgba(31, 41, 55, 0.06);
  transition: transform 0.28s ease, box-shadow 0.28s ease;
}
.metric-card.changed {
  transform: translateY(-2px);
  box-shadow: 0 16px 30px rgba(64, 158, 255, 0.16);
}
.metric-card::before {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 4px;
}
.metric-card.blue::before { background: #409eff; }
.metric-card.green::before { background: #35b779; }
.metric-card.purple::before { background: #7c6ee6; }
.metric-card.amber::before { background: #e6a23c; }
.metric-card.red::before { background: #f56c6c; }
.metric-icon {
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: #f3f6fb;
  color: #344675;
  font-size: 22px;
}
.metric-body {
  min-width: 0;
}
.metric-label {
  color: #6b7280;
  font-size: 13px;
}
.metric-value {
  margin-top: 6px;
  color: #111827;
  font-size: 30px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  transition: color 0.25s ease, transform 0.25s ease;
}
.metric-card.changed .metric-value {
  color: #409eff;
  animation: numberPop 0.7s ease;
}
.metric-note {
  margin-top: 4px;
  color: #9ca3af;
  font-size: 12px;
}
.insight-band {
  display: grid;
  grid-template-columns: 160px 160px 1fr;
  gap: 12px;
  margin: 14px 0;
}
.insight-item {
  min-height: 72px;
  padding: 14px 16px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #e5e7eb;
}
.insight-label {
  color: #6b7280;
  font-size: 13px;
}
.insight-value {
  margin-top: 6px;
  color: #263238;
  font-size: 24px;
  font-weight: 700;
}
.insight-value.danger {
  color: #f56c6c;
}
.status-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  color: #263238;
  font-weight: 600;
}
.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.status-dot.safe { background: #35b779; }
.status-dot.warning { background: #e6a23c; }
.status-dot.danger { background: #f56c6c; }
.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(320px, 0.65fr);
  gap: 14px;
}
.panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 10px 24px rgba(31, 41, 55, 0.05);
}
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}
.panel-title {
  color: #263238;
  font-size: 17px;
  font-weight: 700;
}
.panel-subtitle {
  margin-top: 4px;
  color: #8a94a6;
  font-size: 13px;
}
.audit-table {
  border-radius: 8px;
  overflow: hidden;
}
.distribution-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.distribution-item {
  padding: 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
}
.role-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}
.role-name {
  color: #263238;
  font-weight: 700;
}
.role-code {
  margin-top: 2px;
  color: #8a94a6;
  font-size: 12px;
  font-family: monospace;
}
.role-count {
  color: #344675;
  font-weight: 700;
}
.bar-track {
  height: 10px;
  border-radius: 999px;
  background: #e5e7eb;
  overflow: hidden;
}
.bar-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #409eff, #35b779);
  transition: width 0.9s cubic-bezier(0.22, 1, 0.36, 1);
}
.empty-state {
  color: #9ca3af;
  text-align: center;
  padding: 32px 0;
}
@media (max-width: 1180px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(160px, 1fr));
  }
  .content-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 720px) {
  .page-head,
  .panel-head {
    flex-direction: column;
    gap: 10px;
  }
  .head-actions {
    width: 100%;
    justify-content: space-between;
  }
  .metric-grid,
  .insight-band {
    grid-template-columns: 1fr;
  }
}
@keyframes livePulse {
  0% {
    box-shadow: 0 0 0 0 rgba(53, 183, 121, 0.45);
  }
  70% {
    box-shadow: 0 0 0 8px rgba(53, 183, 121, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(53, 183, 121, 0);
  }
}
@keyframes numberPop {
  0% {
    transform: scale(1);
  }
  45% {
    transform: scale(1.08);
  }
  100% {
    transform: scale(1);
  }
}
</style>
