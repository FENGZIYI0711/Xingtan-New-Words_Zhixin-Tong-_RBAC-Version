<template>
  <div class="rbac-page">
    <div class="page-head">
      <div>
        <div class="title">资源回收站</div>
        <div class="subtitle">已删除资源可恢复，也可由有权限的用户彻底删除</div>
      </div>
      <div class="actions">
        <el-button icon="el-icon-back" @click="$router.push('/fileManager')">资源管理器</el-button>
        <el-button icon="el-icon-refresh" @click="loadTrash">刷新</el-button>
      </div>
    </div>

    <el-table :data="trash" class="resource-table" v-loading="loading">
      <el-table-column label="名称" min-width="220">
        <template slot-scope="scope">
          <div class="name-cell">
            <i :class="scope.row.type === 'FOLDER' ? 'el-icon-folder-delete' : 'el-icon-document-delete'" />
            <span>{{ scope.row.name }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="90">
        <template slot-scope="scope">{{ scope.row.type === 'FOLDER' ? '文件夹' : '文件' }}</template>
      </el-table-column>
      <el-table-column label="大小" width="120">
        <template slot-scope="scope">{{ scope.row.type === 'FOLDER' ? '-' : formatSize(scope.row.size) }}</template>
      </el-table-column>
      <el-table-column prop="ownerName" label="所有者" width="120"></el-table-column>
      <el-table-column prop="updatedAt" label="删除时间" width="180"></el-table-column>
      <el-table-column label="操作" width="180">
        <template slot-scope="scope">
          <el-button v-if="hasPermission('FILE_DELETE')" size="mini" type="success" @click="restore(scope.row)">恢复</el-button>
          <el-button v-if="hasPermission('FILE_DELETE')" size="mini" type="danger" @click="purge(scope.row)">彻底删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "RecycleBin",
  data() {
    return {
      user: localStorage.getItem("user") ? JSON.parse(localStorage.getItem("user")) : {},
      access: { permissions: [] },
      trash: [],
      loading: false
    }
  },
  created() {
    this.loadAccess();
    this.loadTrash();
  },
  methods: {
    loadAccess() {
      request.get('/rbac/me').then(res => {
        if (res.code === '0') this.access = res.data || { permissions: [] };
      }).catch(() => {});
    },
    permissionCodes() {
      return (this.access.permissions || []).map(p => p.code);
    },
    hasPermission(code) {
      if (this.user.role === 'ADMIN') return true;
      return this.permissionCodes().includes(code);
    },
    loadTrash() {
      this.loading = true;
      request.get('/fileResource/trash').then(res => {
        this.loading = false;
        if (res.code === '0') {
          this.trash = res.data || [];
        } else {
          this.$message.error(res.msg);
        }
      }).catch(() => {
        this.loading = false;
        this.$message.error('加载回收站失败');
      });
    },
    restore(row) {
      this.$confirm('确定恢复该资源吗？', '恢复确认', { type: 'warning' }).then(() => {
        request.post('/fileResource/trash/' + row.id + '/restore').then(res => {
          if (res.code === '0') {
            this.$message.success('资源已恢复');
            this.loadTrash();
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    purge(row) {
      this.$confirm('彻底删除后不可恢复，确定继续吗？', '彻底删除确认', { type: 'error' }).then(() => {
        request.delete('/fileResource/trash/' + row.id + '/purge').then(res => {
          if (res.code === '0') {
            this.$message.success('资源已彻底删除');
            this.loadTrash();
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    formatSize(size) {
      if (!size) return '0 B';
      if (size < 1024) return size + ' B';
      if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB';
      return (size / 1024 / 1024).toFixed(1) + ' MB';
    }
  }
}
</script>

<style scoped>
.rbac-page {
  background: rgba(255, 255, 255, 0.82);
  border-radius: 12px;
  padding: 20px;
  min-height: 70vh;
}
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.title {
  font-size: 22px;
  font-weight: bold;
  color: #344675;
}
.subtitle {
  margin-top: 6px;
  color: #777;
}
.actions {
  display: flex;
  gap: 8px;
  align-items: center;
}
.resource-table {
  border-radius: 8px;
  overflow: hidden;
}
.name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
}
.name-cell i {
  color: #909399;
  font-size: 18px;
}
</style>
