<template>
  <div class="main-body-content">
    <div style="width: 100%; border: none; box-shadow: 0 4px 12px rgba(0,0,0,0.1); background-color: #FFF8F0; border-radius: 15px; padding: 20px; min-height: 80vh;">
      <div style="font-size: 20px; font-weight: bold; color: #5D4037; margin-bottom: 20px; border-bottom: 2px solid #FFE4C4; padding-bottom: 10px;">
        <i class="el-icon-bell"></i> 系统通知
      </div>
      
      <div v-if="notifications.length === 0" style="text-align: center; color: #999; margin-top: 50px;">
        暂无通知
      </div>

      <div v-for="item in notifications" :key="item.id" class="notice-item">
        <div style="display: flex; align-items: center;">
          <img :src="item.fromavatar || defaultAvatar" style="width: 50px; height: 50px; border-radius: 50%; margin-right: 15px; border: 2px solid #fff; box-shadow: 0 2px 5px rgba(0,0,0,0.1);">
          <div style="flex: 1;">
            <div style="font-weight: bold; color: #5D4037; font-size: 16px;">
              {{ item.fromuser ? item.fromuser.substring(item.fromuser.indexOf('_') + 1) : '未知用户' }}
              <span style="font-weight: normal; font-size: 14px; color: #888; margin-left: 10px;">{{ item.time }}</span>
            </div>
            
            <!-- Group Join Request -->
            <div v-if="item.type === 'apply_join'" style="margin-top: 5px; color: #666;">
              <span style="color: #E65100; font-weight: bold;">申请加入群聊</span>
              <div style="background-color: #FFF3E0; padding: 10px; border-radius: 8px; margin-top: 5px; border: 1px solid #FFE0B2;">
                <div>群组：{{ parseContent(item.content).roomName }} <span v-if="parseContent(item.content).roomNo">({{ parseContent(item.content).roomNo }})</span></div>
                <div v-if="parseContent(item.content).reason">理由：{{ parseContent(item.content).reason }}</div>
              </div>
            </div>

            <!-- Friend Request -->
            <div v-if="item.type === 'apply_friend'" style="margin-top: 5px; color: #666;">
              <span style="color: #E65100; font-weight: bold;">申请添加您为好友</span>
              <div style="background-color: #FFF3E0; padding: 10px; border-radius: 8px; margin-top: 5px; border: 1px solid #FFE0B2;">
                {{ item.content }}
              </div>
            </div>

            <!-- Agree Friend -->
            <div v-if="item.type === 'agree_friend'" style="margin-top: 5px; color: #666;">
              <span style="color: #67C23A; font-weight: bold;">好友申请已通过</span>
              <div style="background-color: #F0F9EB; padding: 10px; border-radius: 8px; margin-top: 5px; border: 1px solid #E1F3D8;">
                {{ item.content }}
              </div>
            </div>

            <!-- Agree Join -->
            <div v-if="item.type === 'agree_join'" style="margin-top: 5px; color: #666;">
              <span style="color: #67C23A; font-weight: bold;">入群申请已通过</span>
              <div style="background-color: #F0F9EB; padding: 10px; border-radius: 8px; margin-top: 5px; border: 1px solid #E1F3D8;">
                {{ item.content }}
              </div>
            </div>
          </div>
          
          <div style="margin-left: 20px;">
             <div v-if="item.type === 'apply_join' || item.type === 'apply_friend'">
                <el-button v-if="!item.handled" type="primary" size="small" @click="handleAgree(item)" style="background: linear-gradient(to right, #FFB74D, #FF9800); border: none;">同意</el-button>
                <el-button v-else type="info" size="small" disabled plain>已处理</el-button>
             </div>
             <div v-else>
                <el-button v-if="!item.handled" type="primary" size="small" @click="handleRead(item)" style="background: linear-gradient(to right, #FFB74D, #FF9800); border: none;">我知道了</el-button>
                <el-button v-else type="info" size="small" disabled plain>已读</el-button>
             </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";

export default {
  data() {
    return {
      user: {},
      notifications: [],
      defaultAvatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'
    }
  },
  mounted() {
    this.user = JSON.parse(localStorage.getItem('user') || "{}")
    this.loadNotifications()
  },
  methods: {
    loadNotifications() {
      if (!this.user.role) return;
      let username = this.user.role + '_' + this.user.name;
      request.get('/imsingle/notifications?toUser=' + username).then(res => {
        if (res.code === '0') {
          this.notifications = res.data.map(item => {
             item.handled = (item.readed === 1); 
             return item;
          });
        }
      })
    },
    parseContent(content) {
      try {
        return JSON.parse(content);
      } catch (e) {
        return {};
      }
    },
    handleRead(item) {
        request.post('/imsingle/read/' + item.id).then(res => {
            if (res.code === '0') {
                item.handled = true;
                this.$bus.$emit('updateUnReadCount');
            }
        })
    },
    handleAgree(item) {
      if (item.type === 'apply_join') {
        let content = this.parseContent(item.content);
        request.post('/imRoom/' + content.roomId + '/approveJoin', {
            applicantId: content.applicantId,
            messageId: item.id
        }).then(res => {
          if (res.code === '0') {
            this.$message.success('已批准');
            item.handled = true;
            this.$bus.$emit('updateUnReadCount');
          } else {
            this.$message.error(res.msg);
          }
        })
      } else if (item.type === 'apply_friend') {
        request.get('/user').then(res => {
            if (res.code === '0') {
                let all = res.data;
                let applicant = all.find(u => (u.role + '_' + u.name) === item.fromuser);
                if (applicant) {
                    request.post('/friend/approve', {
                        applicantId: applicant.id,
                        messageId: item.id
                    }).then(r => {
                        if (r.code === '0') {
                            this.$message.success('已添加好友');
                            item.handled = true;
                            this.$bus.$emit('updateUnReadCount');
                        } else {
                            this.$message.error(r.msg);
                        }
                    })
                } else {
                    this.$message.error('找不到申请人信息');
                }
            }
        })
      }
    }
  }
}
</script>

<style scoped>
.notice-item {
  background-color: #fff;
  border-radius: 10px;
  padding: 15px;
  margin-bottom: 15px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
  transition: all 0.3s;
  border: 1px solid #FFF3E0;
}
.notice-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 5px 15px rgba(0,0,0,0.1);
}
</style>
