<template>
  <div class="matrix-page">
    <div class="page-head">
      <div>
        <div class="title">权限矩阵</div>
        <div class="subtitle">横向查看角色与权限的映射关系，适合答辩展示和安全审计</div>
      </div>
      <div class="actions">
        <el-button icon="el-icon-refresh" @click="load">刷新</el-button>
        <el-button type="primary" icon="el-icon-check" @click="saveAll">保存矩阵</el-button>
      </div>
    </div>

    <el-table :data="roles" border class="matrix-table" v-loading="loading">
      <el-table-column fixed prop="name" label="角色" width="150">
        <template slot-scope="scope">
          <div class="role-name">{{ scope.row.name }}</div>
          <div class="role-code">{{ scope.row.code }}</div>
        </template>
      </el-table-column>
      <el-table-column
          v-for="permission in permissions"
          :key="permission.id"
          :label="permission.name"
          min-width="110">
        <template slot="header">
          <div class="permission-head">
            <div>{{ permission.name }}</div>
            <div>{{ permission.code }}</div>
          </div>
        </template>
        <template slot-scope="scope">
          <el-checkbox v-model="matrix[key(scope.row.id, permission.id)]"></el-checkbox>
        </template>
      </el-table-column>
    </el-table>

    <div class="legend">
      <span><i class="dot file"></i> 文件权限：读、下载、上传、新建、更新、删除</span>
      <span><i class="dot admin"></i> 管理权限：角色管理、权限分配、审计查看</span>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "PermissionMatrix",
  data() {
    return {
      loading: false,
      roles: [],
      permissions: [],
      matrix: {}
    }
  },
  created() {
    this.load();
  },
  methods: {
    key(roleId, permissionId) {
      return roleId + '_' + permissionId;
    },
    load() {
      this.loading = true;
      Promise.all([
        request.get('/rbac/roles'),
        request.get('/rbac/permissions')
      ]).then(([roleRes, permissionRes]) => {
        if (roleRes.code !== '0') throw new Error(roleRes.msg);
        if (permissionRes.code !== '0') throw new Error(permissionRes.msg);
        this.roles = roleRes.data || [];
        this.permissions = permissionRes.data || [];
        this.matrix = {};
        return Promise.all(this.roles.map(role => request.get('/rbac/roles/' + role.id + '/permissions').then(res => {
          if (res.code === '0') {
            (res.data || []).forEach(permissionId => {
              this.$set(this.matrix, this.key(role.id, permissionId), true);
            });
          }
        })));
      }).then(() => {
        this.loading = false;
      }).catch((e) => {
        this.loading = false;
        this.$message.error(e.message || '加载权限矩阵失败');
      });
    },
    saveAll() {
      const jobs = this.roles.map(role => {
        const ids = this.permissions
            .filter(permission => this.matrix[this.key(role.id, permission.id)])
            .map(permission => permission.id);
        return request.put('/rbac/roles/' + role.id + '/permissions', ids);
      });
      Promise.all(jobs).then(results => {
        const failed = results.find(item => item.code !== '0');
        if (failed) {
          this.$message.error(failed.msg || '保存失败');
        } else {
          this.$message.success('权限矩阵已保存');
        }
      }).catch(() => {
        this.$message.error('保存失败');
      });
    }
  }
}
</script>

<style scoped>
.matrix-page {
  background: rgba(255, 255, 255, 0.86);
  border-radius: 12px;
  padding: 20px;
}
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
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
}
.role-name {
  font-weight: bold;
  color: #5d4037;
}
.role-code {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}
.permission-head {
  font-size: 12px;
  line-height: 1.4;
}
.permission-head div:last-child {
  color: #999;
  font-family: monospace;
}
.legend {
  display: flex;
  gap: 18px;
  color: #777;
  margin-top: 12px;
}
.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 6px;
}
.dot.file {
  background: #409eff;
}
.dot.admin {
  background: #e6a23c;
}
</style>
