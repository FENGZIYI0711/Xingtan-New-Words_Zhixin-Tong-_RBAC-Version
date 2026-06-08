<template>
  <div class="rbac-page">
    <div class="page-head">
      <div>
        <div class="title">角色与权限管理</div>
        <div class="subtitle">维护 RBAC 角色、权限映射和用户角色分配</div>
      </div>
      <el-button type="primary" icon="el-icon-plus" @click="openRoleDialog()">新增角色</el-button>
    </div>

    <div class="layout">
      <el-card class="panel" shadow="never">
        <div slot="header">角色列表</div>
        <el-table :data="roles" highlight-current-row @current-change="selectRole">
          <el-table-column prop="code" label="编码"></el-table-column>
          <el-table-column prop="name" label="名称"></el-table-column>
          <el-table-column label="启用" width="70">
            <template slot-scope="scope">
              <el-tag size="mini" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '是' : '否' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template slot-scope="scope">
              <el-button size="mini" @click.stop="openRoleDialog(scope.row)">编辑</el-button>
              <el-button size="mini" type="danger" @click.stop="deleteRole(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card class="panel" shadow="never">
        <div slot="header">
          权限分配
          <span v-if="currentRole" class="hint">当前角色：{{ currentRole.name }}</span>
        </div>
        <div v-if="!currentRole" class="empty">请选择一个角色</div>
        <div v-else>
          <el-checkbox-group v-model="checkedPermissionIds">
            <div v-for="item in permissions" :key="item.id" class="permission-item">
              <el-checkbox :label="item.id">
                <span class="permission-code">{{ item.code }}</span>
                <span>{{ item.name }}</span>
                <span class="desc">{{ item.description }}</span>
              </el-checkbox>
            </div>
          </el-checkbox-group>
          <el-button type="primary" style="margin-top: 16px" @click="saveRolePermissions">保存权限</el-button>
        </div>
      </el-card>
    </div>

    <el-card class="user-panel" shadow="never">
      <div slot="header">用户角色分配</div>
      <el-table :data="users">
        <el-table-column prop="name" label="姓名"></el-table-column>
        <el-table-column prop="studentId" label="学号/工号"></el-table-column>
        <el-table-column prop="role" label="旧角色字段"></el-table-column>
        <el-table-column label="操作" width="140">
          <template slot-scope="scope">
            <el-button size="mini" type="primary" @click="openUserRoleDialog(scope.row)">分配角色</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog title="角色信息" :visible.sync="roleDialog" width="420px">
      <el-form :model="roleForm" label-width="80px">
        <el-form-item label="编码">
          <el-input v-model="roleForm.code" placeholder="例如 FILE_ADMIN"></el-input>
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="roleForm.name"></el-input>
        </el-form-item>
        <el-form-item label="说明">
          <el-input type="textarea" v-model="roleForm.description"></el-input>
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="roleForm.enabled"></el-switch>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="roleDialog = false">取消</el-button>
        <el-button type="primary" @click="saveRole">保存</el-button>
      </div>
    </el-dialog>

    <el-dialog :title="'分配角色 - ' + (selectedUser ? selectedUser.name : '')" :visible.sync="userRoleDialog" width="420px">
      <el-select v-model="checkedRoleIds" multiple style="width: 100%" placeholder="请选择角色">
        <el-option v-for="item in roles" :key="item.id" :label="item.name + ' (' + item.code + ')'" :value="item.id"></el-option>
      </el-select>
      <div slot="footer">
        <el-button @click="userRoleDialog = false">取消</el-button>
        <el-button type="primary" @click="saveUserRoles">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "RoleManage",
  data() {
    return {
      roles: [],
      permissions: [],
      users: [],
      currentRole: null,
      checkedPermissionIds: [],
      roleDialog: false,
      roleForm: { code: '', name: '', description: '', enabled: true },
      userRoleDialog: false,
      selectedUser: null,
      checkedRoleIds: []
    }
  },
  created() {
    this.loadAll();
  },
  methods: {
    loadAll() {
      this.loadRoles();
      this.loadPermissions();
      this.loadUsers();
    },
    loadRoles() {
      request.get('/rbac/roles').then(res => {
        if (res.code === '0') this.roles = res.data || [];
        else this.$message.error(res.msg);
      });
    },
    loadPermissions() {
      request.get('/rbac/permissions').then(res => {
        if (res.code === '0') this.permissions = res.data || [];
        else this.$message.error(res.msg);
      });
    },
    loadUsers() {
      request.get('/user').then(res => {
        if (res.code === '0') this.users = (res.data || []).filter(u => u.role !== 'ADMIN');
      });
    },
    selectRole(row) {
      this.currentRole = row;
      if (!row) return;
      request.get('/rbac/roles/' + row.id + '/permissions').then(res => {
        if (res.code === '0') this.checkedPermissionIds = res.data || [];
      });
    },
    saveRolePermissions() {
      if (!this.currentRole) return;
      request.put('/rbac/roles/' + this.currentRole.id + '/permissions', this.checkedPermissionIds).then(res => {
        if (res.code === '0') this.$message.success('权限已保存');
        else this.$message.error(res.msg);
      });
    },
    openRoleDialog(row) {
      this.roleForm = row ? Object.assign({}, row) : { code: '', name: '', description: '', enabled: true };
      this.roleDialog = true;
    },
    saveRole() {
      request.post('/rbac/roles', this.roleForm).then(res => {
        if (res.code === '0') {
          this.$message.success('保存成功');
          this.roleDialog = false;
          this.loadRoles();
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    deleteRole(row) {
      this.$confirm('确定删除角色 ' + row.name + ' 吗？', '提示', { type: 'warning' }).then(() => {
        request.delete('/rbac/roles/' + row.id).then(res => {
          if (res.code === '0') {
            this.$message.success('删除成功');
            this.loadRoles();
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    openUserRoleDialog(user) {
      this.selectedUser = user;
      request.get('/rbac/users/' + user.id + '/roles').then(res => {
        this.checkedRoleIds = res.code === '0' ? (res.data || []) : [];
        this.userRoleDialog = true;
      });
    },
    saveUserRoles() {
      if (!this.selectedUser) return;
      request.put('/rbac/users/' + this.selectedUser.id + '/roles', this.checkedRoleIds).then(res => {
        if (res.code === '0') {
          this.$message.success('用户角色已保存');
          this.userRoleDialog = false;
        } else {
          this.$message.error(res.msg);
        }
      });
    }
  }
}
</script>

<style scoped>
.rbac-page {
  background: rgba(255, 255, 255, 0.82);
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
.subtitle, .hint, .desc {
  color: #777;
  font-size: 13px;
}
.layout {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.panel {
  min-height: 360px;
}
.permission-item {
  line-height: 34px;
}
.permission-code {
  display: inline-block;
  width: 150px;
  font-family: monospace;
  color: #8b4513;
}
.desc {
  margin-left: 8px;
}
.empty {
  color: #999;
  padding: 40px 0;
  text-align: center;
}
.user-panel {
  margin-top: 16px;
}
</style>
