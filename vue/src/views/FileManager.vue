<template>
  <div class="rbac-page">
    <div class="page-head">
      <div>
        <div class="title">RBAC 资源管理器</div>
        <div class="subtitle">基于角色权限控制文件的读取、上传、更新和删除</div>
      </div>
      <div class="actions">
        <el-button icon="el-icon-refresh" @click="loadChildren(currentParentId)">刷新</el-button>
        <el-button v-if="hasPermission('AUDIT_VIEW')" icon="el-icon-delete" @click="$router.push('/recycleBin')">回收站</el-button>
        <el-button v-if="hasPermission('FILE_CREATE')" type="primary" icon="el-icon-folder-add" @click="folderDialog = true">新建文件夹</el-button>
        <el-upload
            v-if="hasPermission('FILE_UPLOAD')"
            :action="apiUploadUrl"
            :headers="uploadHeaders"
            :data="uploadData"
            :show-file-list="false"
            :on-success="handleUploadSuccess"
            :on-error="handleUploadError">
          <el-button type="success" icon="el-icon-upload">上传文件</el-button>
        </el-upload>
      </div>
    </div>

    <div class="breadcrumb">
      <el-button type="text" @click="goRoot">根目录</el-button>
      <span v-for="(item, index) in breadcrumbs" :key="item.id">
        <span class="separator">/</span>
        <el-button type="text" @click="goBreadcrumb(index)">{{ item.name }}</el-button>
      </span>
    </div>

    <el-table :data="resources" class="resource-table" v-loading="loading" @row-dblclick="handleRowDblClick">
      <el-table-column label="名称" min-width="220">
        <template slot-scope="scope">
          <div class="name-cell">
            <i :class="scope.row.type === 'FOLDER' ? 'el-icon-folder' : 'el-icon-document'" />
            <span>{{ scope.row.name }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="type" label="类型" width="90">
        <template slot-scope="scope">{{ scope.row.type === 'FOLDER' ? '文件夹' : '文件' }}</template>
      </el-table-column>
      <el-table-column label="大小" width="120">
        <template slot-scope="scope">{{ scope.row.type === 'FOLDER' ? '-' : formatSize(scope.row.size) }}</template>
      </el-table-column>
      <el-table-column prop="ownerName" label="所有者" width="120"></el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" width="180"></el-table-column>
      <el-table-column label="操作" width="520">
        <template slot-scope="scope">
          <el-button v-if="scope.row.type === 'FOLDER' && hasPermission('FILE_READ')" size="mini" @click="enterFolder(scope.row)">打开</el-button>
          <el-button v-if="scope.row.type === 'FILE' && hasPermission('FILE_READ')" size="mini" @click="preview(scope.row)">预览</el-button>
          <el-button v-if="scope.row.type === 'FILE' && hasPermission('FILE_DOWNLOAD')" size="mini" type="success" @click="download(scope.row)">下载</el-button>
          <el-button v-if="scope.row.type === 'FILE' && hasPermission('FILE_DOWNLOAD')" size="mini" type="info" @click="openShare(scope.row)">分享</el-button>
          <el-button v-if="hasPermission('FILE_UPDATE')" size="mini" type="warning" @click="openRename(scope.row)">重命名</el-button>
          <el-button v-if="hasPermission('PERMISSION_MANAGE')" size="mini" type="primary" @click="openAcl(scope.row)">权限</el-button>
          <el-button v-if="hasPermission('FILE_DELETE')" size="mini" type="danger" @click="remove(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="新建文件夹" :visible.sync="folderDialog" width="360px">
      <el-input v-model="folderName" placeholder="请输入文件夹名称"></el-input>
      <div slot="footer">
        <el-button @click="folderDialog = false">取消</el-button>
        <el-button type="primary" @click="createFolder">确定</el-button>
      </div>
    </el-dialog>

    <el-dialog title="重命名资源" :visible.sync="renameDialog" width="360px">
      <el-input v-model="renameForm.name" placeholder="请输入新名称"></el-input>
      <div slot="footer">
        <el-button @click="renameDialog = false">取消</el-button>
        <el-button type="primary" @click="renameResource">保存</el-button>
      </div>
    </el-dialog>

    <el-dialog :title="'文件级权限 - ' + (aclResource ? aclResource.name : '')" :visible.sync="aclDialog" width="760px">
      <div class="acl-tip">
        勾选后，该资源会启用文件级 ACL；子资源默认继承最近一级文件夹 ACL。若不配置 ACL，则按全局角色权限判断。
      </div>
      <el-table :data="roles" size="mini" border>
        <el-table-column prop="name" label="角色" width="150"></el-table-column>
        <el-table-column v-for="permission in filePermissions" :key="permission.id" :label="permission.name" min-width="100">
          <template slot-scope="scope">
            <el-checkbox v-model="aclMatrix[aclKey(scope.row.id, permission.id)]"></el-checkbox>
          </template>
        </el-table-column>
      </el-table>
      <div slot="footer">
        <el-button @click="aclDialog = false">取消</el-button>
        <el-button type="warning" @click="clearAcl">清空 ACL</el-button>
        <el-button type="primary" @click="saveAcl">保存权限</el-button>
      </div>
    </el-dialog>

    <el-dialog :title="'分享文件 - ' + (shareResource ? shareResource.name : '')" :visible.sync="shareDialog" width="780px">
      <el-form :model="shareForm" label-width="110px" size="small">
        <el-form-item label="过期时间">
          <el-date-picker
              v-model="shareForm.expireAt"
              type="datetime"
              value-format="yyyy-MM-dd HH:mm:ss"
              placeholder="不设置则长期有效">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="提取码">
          <el-input v-model="shareForm.accessCode" maxlength="32" clearable placeholder="不填写则无需提取码"></el-input>
        </el-form-item>
        <el-form-item label="最大下载次数">
          <el-input-number v-model="shareForm.maxDownloads" :min="0" :max="9999"></el-input-number>
          <span class="form-note">0 表示不限次数</span>
        </el-form-item>
        <el-form-item label="匿名访问">
          <el-switch v-model="shareForm.allowAnonymous"></el-switch>
        </el-form-item>
        <el-form-item v-if="currentShareUrl" label="分享链接">
          <div class="share-link-row">
            <el-input v-model="currentShareUrl" readonly></el-input>
            <el-button type="primary" @click="copyShareUrl(currentShareUrl)">复制</el-button>
          </div>
        </el-form-item>
      </el-form>
      <el-divider></el-divider>
      <el-table :data="shareLinks" size="mini" border>
        <el-table-column label="分享链接" min-width="210">
          <template slot-scope="scope">
            <el-button type="text" @click="copyShareUrl(sharePageUrl(scope.row.token))">{{ sharePageUrl(scope.row.token) }}</el-button>
          </template>
        </el-table-column>
        <el-table-column label="过期时间" width="160">
          <template slot-scope="scope">{{ scope.row.expireAt || '长期有效' }}</template>
        </el-table-column>
        <el-table-column label="下载次数" width="110">
          <template slot-scope="scope">{{ scope.row.downloadCount || 0 }} / {{ scope.row.maxDownloads || '不限' }}</template>
        </el-table-column>
        <el-table-column label="匿名" width="70">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scope.row.allowAnonymous ? 'success' : 'warning'">{{ scope.row.allowAnonymous ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template slot-scope="scope">
            <el-button v-if="scope.row.enabled && hasPermission('FILE_UPDATE')" type="text" size="mini" @click="disableShare(scope.row)">停用</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div slot="footer">
        <el-button @click="shareDialog = false">关闭</el-button>
        <el-button type="primary" @click="createShare">生成链接</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import request from "@/utils/request";
import config from "@/config";

export default {
  name: "FileManager",
  data() {
    return {
      user: localStorage.getItem("user") ? JSON.parse(localStorage.getItem("user")) : {},
      access: { permissions: [] },
      resources: [],
      currentParentId: null,
      breadcrumbs: [],
      loading: false,
      folderDialog: false,
      folderName: '',
      renameDialog: false,
      renameForm: { id: null, name: '', parentId: null },
      aclDialog: false,
      aclResource: null,
      roles: [],
      permissions: [],
      aclMatrix: {},
      shareDialog: false,
      shareResource: null,
      shareForm: {
        expireAt: '',
        accessCode: '',
        maxDownloads: 0,
        allowAnonymous: true
      },
      shareLinks: [],
      currentShareUrl: '',
      uploadUrl: ''
    }
  },
  computed: {
    apiUploadUrl() {
      return config.baseUrl + '/fileResource/upload';
    },
    uploadHeaders() {
      return { token: this.user.token || '' }
    },
    uploadData() {
      return { parentId: this.currentParentId || '' }
    },
    filePermissions() {
      return this.permissions.filter(p => p.resourceType === 'FILE');
    }
  },
  created() {
    this.loadAccess();
    this.loadChildren(null);
  },
  methods: {
    loadAccess() {
      request.get('/rbac/me').then(res => {
        if (res.code === '0') {
          this.access = res.data || { permissions: [] };
          this.loadRbacCatalog();
        }
      }).catch(() => {});
    },
    permissionCodes() {
      return (this.access.permissions || []).map(p => p.code);
    },
    hasPermission(code) {
      if (this.user.role === 'ADMIN') return true;
      return this.permissionCodes().includes(code);
    },
    loadRbacCatalog() {
      if (!this.hasPermission('PERMISSION_MANAGE') && this.user.role !== 'ADMIN') return;
      request.get('/rbac/roles').then(res => {
        if (res.code === '0') this.roles = (res.data || []).filter(r => r.enabled !== false);
      }).catch(() => {});
      request.get('/rbac/permissions').then(res => {
        if (res.code === '0') this.permissions = res.data || [];
      }).catch(() => {});
    },
    loadChildren(parentId) {
      this.loading = true;
      request.get('/fileResource/children', { params: { parentId: parentId || '' } }).then(res => {
        this.loading = false;
        if (res.code === '0') {
          this.resources = res.data || [];
          this.currentParentId = parentId || null;
        } else {
          this.$message.error(res.msg);
        }
      }).catch(() => {
        this.loading = false;
        this.$message.error('加载文件资源失败，请检查数据库迁移是否已执行');
      });
    },
    handleRowDblClick(row) {
      if (row.type === 'FOLDER') this.enterFolder(row);
      else this.preview(row);
    },
    enterFolder(row) {
      this.breadcrumbs.push({ id: row.id, name: row.name });
      this.loadChildren(row.id);
    },
    goRoot() {
      this.breadcrumbs = [];
      this.loadChildren(null);
    },
    goBreadcrumb(index) {
      const target = this.breadcrumbs[index];
      this.breadcrumbs = this.breadcrumbs.slice(0, index + 1);
      this.loadChildren(target.id);
    },
    createFolder() {
      if (!this.folderName) return this.$message.warning('请输入文件夹名称');
      request.post('/fileResource/folder', {
        name: this.folderName,
        parentId: this.currentParentId
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('创建成功');
          this.folderDialog = false;
          this.folderName = '';
          this.loadChildren(this.currentParentId);
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    openRename(row) {
      this.renameForm = { id: row.id, name: row.name, parentId: row.parentId };
      this.renameDialog = true;
    },
    aclKey(roleId, permissionId) {
      return roleId + '_' + permissionId;
    },
    openAcl(row) {
      this.aclResource = row;
      this.aclMatrix = {};
      this.loadRbacCatalog();
      request.get('/fileResource/' + row.id + '/acl').then(res => {
        if (res.code === '0') {
          (res.data || []).forEach(item => {
            this.$set(this.aclMatrix, this.aclKey(item.roleId, item.permissionId), true);
          });
          this.aclDialog = true;
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    saveAcl() {
      if (!this.aclResource) return;
      const items = [];
      this.roles.forEach(role => {
        this.filePermissions.forEach(permission => {
          if (this.aclMatrix[this.aclKey(role.id, permission.id)]) {
            items.push({ roleId: role.id, permissionId: permission.id });
          }
        });
      });
      request.put('/fileResource/' + this.aclResource.id + '/acl', items).then(res => {
        if (res.code === '0') {
          this.$message.success('文件级权限已保存');
          this.aclDialog = false;
          this.loadChildren(this.currentParentId);
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    clearAcl() {
      this.aclMatrix = {};
    },
    openShare(row) {
      this.shareResource = row;
      this.currentShareUrl = '';
      this.shareForm = {
        expireAt: '',
        accessCode: '',
        maxDownloads: 0,
        allowAnonymous: true
      };
      this.shareDialog = true;
      this.loadShares();
    },
    loadShares() {
      if (!this.shareResource) return;
      request.get('/fileResource/' + this.shareResource.id + '/shares').then(res => {
        if (res.code === '0') {
          this.shareLinks = res.data || [];
        } else {
          this.$message.error(res.msg);
        }
      }).catch(() => {
        this.$message.error('加载分享链接失败');
      });
    },
    createShare() {
      if (!this.shareResource) return;
      request.post('/fileResource/' + this.shareResource.id + '/share', this.shareForm).then(res => {
        if (res.code === '0') {
          const data = res.data || {};
          const share = data.share || {};
          this.currentShareUrl = this.sharePageUrl(share.token);
          this.$message.success('分享链接已生成');
          this.loadShares();
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    disableShare(row) {
      this.$confirm('确定停用这个分享链接吗？', '停用确认', { type: 'warning' }).then(() => {
        request.delete('/fileResource/share/' + row.id).then(res => {
          if (res.code === '0') {
            this.$message.success('分享链接已停用');
            this.loadShares();
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    sharePageUrl(token) {
      return window.location.origin + '/share/' + token;
    },
    copyShareUrl(url) {
      if (!url) return;
      if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => {
          this.$message.success('链接已复制');
        }).catch(() => {
          this.$message.warning('复制失败，请手动复制');
        });
      } else {
        this.$message.warning('当前浏览器不支持自动复制');
      }
    },
    renameResource() {
      request.put('/fileResource/' + this.renameForm.id, this.renameForm).then(res => {
        if (res.code === '0') {
          this.$message.success('更新成功');
          this.renameDialog = false;
          this.loadChildren(this.currentParentId);
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    remove(row) {
      this.$confirm('确定删除该资源吗？', '删除确认', { type: 'warning' }).then(() => {
        request.delete('/fileResource/' + row.id).then(res => {
          if (res.code === '0') {
            this.$message.success('删除成功');
            this.loadChildren(this.currentParentId);
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    handleUploadSuccess(res) {
      if (res.code === '0') {
        this.$message.success('上传成功');
        this.loadChildren(this.currentParentId);
      } else {
        this.$message.error(res.msg || '上传失败');
      }
    },
    handleUploadError() {
      this.$message.error('上传失败');
    },
    tokenQuery() {
      return '?token=' + encodeURIComponent(this.user.token || '');
    },
    download(row) {
      window.open(config.baseUrl + '/fileResource/' + row.id + '/download' + this.tokenQuery());
    },
    preview(row) {
      window.open(config.baseUrl + '/fileResource/' + row.id + '/preview' + this.tokenQuery());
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
.breadcrumb {
  padding: 10px 12px;
  background: #fff8f0;
  border: 1px solid #ffe4c4;
  border-radius: 8px;
  margin-bottom: 12px;
}
.separator {
  color: #999;
  margin: 0 2px;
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
  color: #e6a23c;
  font-size: 18px;
}
.acl-tip {
  color: #8b4513;
  background: #fff8f0;
  border: 1px solid #ffe4c4;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 12px;
  line-height: 1.6;
}
.form-note {
  margin-left: 10px;
  color: #909399;
}
.share-link-row {
  display: flex;
  gap: 8px;
}
</style>
