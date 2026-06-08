<template>
  <div style="width: 50%; margin-top: 20px">
    <el-form :model="user">
      <el-form-item label="头像" label-width="15%">
        <div style="display: flex; align-items: center">
          <el-upload :action="config.baseUrl + '/files/upload'" ref="tx" :on-success="txSuccessUpload" :show-file-list="false">
            <el-button size="small" type="success">点击上传</el-button>
          </el-upload>
          <img v-if="user.avatar" :src="user.avatar" style="width: 50px; height: 50px; margin-left: 20px; border-radius: 50%">
        </div>
      </el-form-item>
      <el-form-item label="姓名" label-width="15%">
        <el-input v-model="user.name" disabled autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item v-if="user.role === 'STUDENT'" label="学号" label-width="15%">
        <el-input v-model="user.studentId" disabled prefix-icon="el-icon-postcard" placeholder="请输入学号/工号" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item v-if="user.role === 'STUDENT'" label="班级" label-width="15%">
        <el-input v-model="user.className" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item v-if="user.role === 'TEACHER'" label="工号" label-width="15%">
        <el-input v-model="user.studentId" disabled prefix-icon="el-icon-postcard" placeholder="请输入学号/工号" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item v-if="user.role === 'TEACHER'" label="工位" label-width="15%">
        <el-input v-model="user.officeLocation" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item label="性别" label-width="15%">
        <el-radio v-model="user.sex" label="男">男</el-radio>
        <el-radio v-model="user.sex" label="女">女</el-radio>
      </el-form-item>
      <el-form-item label="年龄" label-width="15%">
        <el-input v-model="user.age" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item label="电话" label-width="15%">
        <el-input v-model="user.phone" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
    </el-form>
    <div style="text-align: center;">
      <el-button type="primary" @click="submit()">保 存</el-button>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import config from "@/config";

export default {
  data() {
    return {
      config,
      user: localStorage.getItem("user") ? JSON.parse(localStorage.getItem("user")) : {}
    }
  },
  // 页面加载的时候，做一些事情，在created里面
  created() {
    this.load();
  },
  // 定义一些页面上控件出发的事件调用的方法
  methods: {
    load() {
      if (this.user.name) {
        request.get("/user/search", {
          params: {
            name: this.user.name,
            pageNum: 1,
            pageSize: 1
          }
        }).then(res => {
          if (res.code === '0' && res.data.list.length > 0) {
            // 重新赋值前，先保存 token
            let token = this.user.token;
            this.user = res.data.list[0];
            // 恢复 token
            this.user.token = token;
            localStorage.setItem("user", JSON.stringify(this.user));
          }
        })
      }
    },
    submit() {
      if (this.user.phone && this.user.phone.length !== 11) {
        this.$message.warning("手机号必须为11位");
        return;
      }
      request.post("/user", this.user).then(res => {
        if (res.code === '0') {
          this.$message.success("操作成功");
          localStorage.setItem("user", JSON.stringify(this.user));
          this.$bus.$emit('updateAvatar', this.user.avatar)
        } else {
          this.$message.error(res.msg);
        }
      })
    },
    txSuccessUpload(res) {
      this.user.avatar = res.data;
    }
  }
}
</script>

<style scoped>
/* 使 Person 页的输入框样式与注册页一致 */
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
</style>
