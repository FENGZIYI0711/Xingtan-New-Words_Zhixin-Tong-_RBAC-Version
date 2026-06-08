<template>
  <div class="rbac-page">
    <div class="page-head">
      <div>
        <div class="title">文件访问审计</div>
        <div class="subtitle">记录用户对文件资源的读取、下载、上传、更新和删除行为</div>
      </div>
      <el-button icon="el-icon-refresh" @click="load">刷新</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading">
      <el-table-column prop="time" label="时间" width="180"></el-table-column>
      <el-table-column prop="username" label="用户" width="120"></el-table-column>
      <el-table-column prop="action" label="操作" width="140"></el-table-column>
      <el-table-column prop="resourceName" label="资源"></el-table-column>
      <el-table-column prop="ip" label="IP" width="140"></el-table-column>
      <el-table-column label="结果" width="90">
        <template slot-scope="scope">
          <el-tag :type="scope.row.allowed ? 'success' : 'danger'">{{ scope.row.allowed ? '允许' : '拒绝' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="说明"></el-table-column>
    </el-table>

    <el-pagination
        style="margin-top: 12px"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        :current-page="params.pageNum"
        :page-sizes="[10, 20, 50]"
        :page-size="params.pageSize"
        layout="total, sizes, prev, pager, next"
        :total="total">
    </el-pagination>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  name: "FileAudit",
  data() {
    return {
      loading: false,
      tableData: [],
      total: 0,
      params: {
        pageNum: 1,
        pageSize: 10
      }
    }
  },
  created() {
    this.load();
  },
  methods: {
    load() {
      this.loading = true;
      request.get('/fileResource/audit', { params: this.params }).then(res => {
        this.loading = false;
        if (res.code === '0') {
          this.tableData = res.data.list || [];
          this.total = res.data.total || 0;
        } else {
          this.$message.error(res.msg);
        }
      }).catch(() => {
        this.loading = false;
        this.$message.error('加载审计日志失败');
      });
    },
    handleSizeChange(pageSize) {
      this.params.pageSize = pageSize;
      this.load();
    },
    handleCurrentChange(pageNum) {
      this.params.pageNum = pageNum;
      this.load();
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
.subtitle {
  margin-top: 6px;
  color: #777;
}
</style>
