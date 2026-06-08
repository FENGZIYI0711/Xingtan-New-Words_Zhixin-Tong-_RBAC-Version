<template>
  <div>
    <div class="header">
      <div class="header-left">
        <img src="@/assets/logo.png" alt="">
        <div class="title">杏坛新语智课交流厅</div>
      </div>
      <div class="header-center">
        <div class="header-nav">
        </div>
      </div>
      <div class="header-right">
        <div>
          <el-dropdown trigger="click">
            <div class="header-dropdown" style="cursor: pointer">
              <img :src="user.avatar" alt="">
              <div style="margin-left: 10px">
                <span style="color: #505050">{{ user.name }}</span><i class="el-icon-arrow-down" style="margin-left: 5px; color: #505050"></i>
              </div>
            </div>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item>
                <div @click="$router.push('/person')">个人中心</div>
              </el-dropdown-item>
              <el-dropdown-item>
                <div @click="$router.push('/password')">修改密码</div>
              </el-dropdown-item>
              <el-dropdown-item>
                <div style="text-decoration: none" @click="logout">退出</div>
              </el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>
      </div>
    </div>

    <el-container>
      <el-aside style="overflow: hidden; min-height: 100vh; width: 250px; background: linear-gradient(135deg, rgba(255, 253, 245, 0.85), rgba(250, 235, 215, 0.75)); backdrop-filter: blur(20px); border-right: 1px solid rgba(255, 255, 255, 0.8); box-shadow: 5px 0 15px rgba(0, 0, 0, 0.05), inset -1px 0 2px rgba(255, 255, 255, 0.6);">
        <el-menu :default-active="$route.path" :default-openeds="['1','2','3']" router background-color="transparent" text-color="#505050" active-text-color="#A0522D">
          <el-submenu index="1">
            <template slot="title">
              <i class="el-icon-s-home"></i><span>系统首页</span>
            </template>
            <el-menu-item index="/">
              <i class="el-icon-position"></i>
              <span slot="title">系统首页 <span v-if="noticeUnReadCount > 0" style="background-color: #f56c6c; color: white; border-radius: 10px; padding: 0 6px; font-size: 12px; margin-left: 5px;">{{ noticeUnReadCount }}</span></span>
            </el-menu-item>
          </el-submenu>
          <el-submenu index="2">
            <template slot="title">
              <i class="el-icon-s-custom"></i><span>聊天室</span>
            </template>
            <el-menu-item-group>
              <el-menu-item index="/imSingle">
                <i class="el-icon-chat-round"></i>
                <span slot="title">单人聊天 <span v-if="singleUnReadCount > 0" style="background-color: #f56c6c; color: white; border-radius: 10px; padding: 0 6px; font-size: 12px; margin-left: 5px;">{{ singleUnReadCount }}</span></span>
              </el-menu-item>
              <el-menu-item index="/imGroup">
                <i class="el-icon-chat-dot-round"></i>
                <span slot="title">群组聊天 <span v-if="groupUnReadCount > 0" style="background-color: #f56c6c; color: white; border-radius: 10px; padding: 0 6px; font-size: 12px; margin-left: 5px;">{{ groupUnReadCount }}</span></span>
              </el-menu-item>
            </el-menu-item-group>
          </el-submenu>
          <el-menu-item index="/systemNotice">
            <i class="el-icon-message-solid" style="color: black"></i>
            <span slot="title">系统通知 <span v-if="systemNoticeUnReadCount > 0" style="background-color: #f56c6c; color: white; border-radius: 10px; padding: 0 6px; font-size: 12px; margin-left: 5px;">{{ systemNoticeUnReadCount }}</span></span>
          </el-menu-item>
          <el-submenu index="4">
            <template slot="title">
              <i class="el-icon-folder-opened"></i><span>资源访问控制</span>
            </template>
            <el-menu-item index="/securityDashboard" v-if="hasPermission('AUDIT_VIEW')">
              <i class="el-icon-data-analysis"></i>
              <span slot="title">安全仪表盘</span>
            </el-menu-item>
            <el-menu-item index="/fileManager">
              <i class="el-icon-document"></i>
              <span slot="title">资源管理器</span>
            </el-menu-item>
            <el-menu-item index="/recycleBin" v-if="hasPermission('AUDIT_VIEW')">
              <i class="el-icon-delete"></i>
              <span slot="title">资源回收站</span>
            </el-menu-item>
            <el-menu-item index="/roleManage" v-if="hasPermission('ROLE_MANAGE') || hasPermission('PERMISSION_MANAGE')">
              <i class="el-icon-key"></i>
              <span slot="title">角色权限管理</span>
            </el-menu-item>
            <el-menu-item index="/permissionMatrix" v-if="hasPermission('PERMISSION_MANAGE')">
              <i class="el-icon-s-grid"></i>
              <span slot="title">权限矩阵</span>
            </el-menu-item>
            <el-menu-item index="/fileAudit" v-if="hasPermission('AUDIT_VIEW')">
              <i class="el-icon-view"></i>
              <span slot="title">访问审计</span>
            </el-menu-item>
          </el-submenu>
          <el-submenu index="3" v-if="user.role === 'ADMIN'">
            <template slot="title">
              <i class="el-icon-s-tools"></i><span>系统管理</span>
            </template>
            <el-menu-item-group>
              <el-menu-item index="/user">
                <i class="el-icon-user"></i>
                <span slot="title">用户管理</span>
              </el-menu-item>
              <el-menu-item index="/notice">
                <i class="el-icon-bell"></i>
                <span slot="title">系统公告</span>
              </el-menu-item>
              <el-menu-item index="/log">
                <i class="el-icon-document"></i>
                <span slot="title">日志管理</span>
              </el-menu-item>
              <el-menu-item index="logout">
                <i class="el-icon-switch-button"></i>
                <span @click="logout">退出登录</span>
              </el-menu-item>
            </el-menu-item-group>
          </el-submenu>
        </el-menu>
      </el-aside>
      <el-main class="main-content">
        <router-view/>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import request from "@/utils/request";
import config from "@/config";

export default {
  name: "Layout",

  data () {
    return {
      config,
      user: localStorage.getItem("user") ? JSON.parse(localStorage.getItem("user")) : {},
      singleUnReadCount: 0,
      groupUnReadCount: 0,
      noticeUnReadCount: 0,
      systemNoticeUnReadCount: 0,
      rbacAccess: {permissions: [], roles: []},
      groupUsers: [],
      myRoomIds: [],
      groupSendQueue: []
    }
  },

  watch: {
    $route(to, from) {
      if (to.path === '/imGroup') {
        this.groupUnReadCount = 0;
      }
    }
  },

  created() {
    this.$bus.$on('updateAvatar', (avatar) => {
      this.user.avatar = avatar
      localStorage.setItem("user", JSON.stringify(this.user))
    })
    this.$bus.$on('updateUnReadCount', () => {
      this.getSingleUnReadCount()
      this.getSystemNoticeUnReadCount()
    })
    this.$bus.$on('requestGroupData', () => {
      this.$bus.$emit('groupUsersUpdate', this.groupUsers)
    })
    this.$bus.$on('sendGroupMessage', (data) => {
      if (this.groupClient && this.groupClient.readyState === WebSocket.OPEN) {
        this.groupClient.send(JSON.stringify(data))
      } else {
        // 如果当前 websocket 未就绪，则入列，待重连时发送
        this.groupSendQueue.push(data)
        // 仅针对非系统自动消息（如 join）提示用户，避免进入房间时频繁弹窗
        if (data.type !== 'join') {
          this.$message.warning('消息发送延迟：WebSocket 未连接，已入发送队列')
        } else {
          console.log('WebSocket not ready, queued join message for room', data.roomId)
        }
      }
    })
    // 当其它组件（例如 ImSingle）通知已加入房间时，同步本组件的 myRoomIds
    this.$bus.$on('joinedRoom', (roomId) => {
      try {
        if (!this.myRoomIds) this.myRoomIds = []
        const idNum = Number(roomId)
        if (roomId && !this.myRoomIds.includes(idNum)) {
          this.myRoomIds.push(idNum)
        }
      } catch (e) {
        // ignore
      }
    })

    // 同步加入历史（由不同组件发起的加入动作都记录一次历史，离开不删除）
    this.$bus.$on('joinedRoom', (roomId) => {
      try {
        const key = 'joined_room_history_' + (this.user && this.user.id ? this.user.id : '')
        const raw = localStorage.getItem(key)
        let history = raw ? JSON.parse(raw) : []
        if (roomId && !history.includes(roomId)) {
          history.push(roomId)
          localStorage.setItem(key, JSON.stringify(history))
        }
      } catch (e) {
        // ignore
      }
    })

    // 当其他组件触发 joinedRoom（如在其他页面接受邀请），统一刷新房间列表
    this.$bus.$on('joinedRoom', (roomId) => {
      try {
        request.get('/imRoom/my').then(res => {
          if (res.code === '0') {
            this.myRoomIds = res.data.map(r => Number(r.id))
            // Emit event so ImGoup (如果mounted) 能及时刷新 rooms
            this.$bus.$emit('groupRoomsUpdated', res.data)
          }
        }).catch(()=>{})
      } catch (e) {}
    })

    this.$bus.$on('updateNoticeUnReadCount', (count) => {
      this.noticeUnReadCount = count
    })
  },

  mounted() {
    this.getSingleUnReadCount()
    this.getGroupUnReadCount()
    this.getNoticeUnReadCount()
    this.getSystemNoticeUnReadCount()
    this.loadRbacAccess()

    // 建立WebSocket连接以实时更新未读消息数
    this.initWebSocket()
  },

  methods: {
    loadRbacAccess() {
      request.get('/rbac/me').then(res => {
        if (res.code === '0') {
          this.rbacAccess = res.data || {permissions: [], roles: []}
        }
      }).catch(() => {})
    },
    permissionCodes() {
      return (this.rbacAccess.permissions || []).map(p => p.code)
    },
    hasPermission(code) {
      if (this.user.role === 'ADMIN') return true
      return this.permissionCodes().includes(code)
    },
    getSystemNoticeUnReadCount() {
      if (this.user.role) {
         let username = this.user.role + '_' + this.user.name;
         request.get('/imsingle/notifications?toUser=' + username).then(res => {
            if (res.code === '0') {
               this.systemNoticeUnReadCount = res.data.filter(item => item.readed === 0).length;
            }
         })
      }
    },
    getNoticeUnReadCount() {
      request.get("/notice").then(res => {
        if (res.code === '0') {
          let notices = res.data;
          let readNoticeIds = [];
          if (this.user.id) {
            let key = 'read_notices_' + this.user.id;
            let stored = localStorage.getItem(key);
            if (stored) {
              readNoticeIds = JSON.parse(stored);
            }
          }
          let count = 0;
          notices.forEach(notice => {
            if (!readNoticeIds.includes(notice.id)) {
              count++;
            }
          });
          this.noticeUnReadCount = count;
        }
      });
    },
    getGroupUnReadCount() {
      if (this.user.id) {
         request.get('/imGroup/unreadCount/' + this.user.id).then(res => {
            if (res.code === '0') {
               this.groupUnReadCount = res.data;
            }
         })
      }
    },
    getSingleUnReadCount() {
      if (this.user.role) {
         let username = this.user.role + '_' + this.user.name;
         request.get('/imsingle/unReadNums?toUsername=' + username).then(res => {
            let count = 0;
            if (res.code === '0') {
               Object.values(res.data).forEach(v => count += v);
            }
            this.singleUnReadCount = count;
         })
      }
    },
    initWebSocket() {
      // 单人聊天 WebSocket
      this.client = new WebSocket(config.wsUrl + '/imserverSingle')
      this.client.onopen = () => {
        console.log('Layout single websocket open')
      }
      this.client.onmessage = (msg) => {
        if (msg.data) {
          let json = JSON.parse(msg.data)
          let currentUser = this.user.role + '_' + this.user.name
          // 如果是发给我的消息，刷新未读数
          if (json.touser === currentUser) {
            this.getSingleUnReadCount()
            if (json.type === 'apply_join' || json.type === 'apply_friend') {
              this.getSystemNoticeUnReadCount()
            }
          }
        }
      }

      // 群组聊天 WebSocket
      let name = window.btoa(encodeURI(this.user.name))
      let avatar = window.btoa(encodeURI(this.user.avatar))
      let token = this.user && this.user.token ? encodeURIComponent(this.user.token) : ''
      const wsUrl = token ? config.wsUrl + `/imserver/${name}/${avatar}?token=${token}` : config.wsUrl + `/imserver/${name}/${avatar}`
      this.groupClient = new WebSocket(wsUrl)
      this.groupClient.onopen = () => {
        console.log('Layout group websocket open')
        // 自动重连后，恢复当前用户已加入的房间（由服务端的 HTTP 持久化记录决定）
        request.get('/imRoom/my').then(res => {
          if (res.code === '0' && Array.isArray(res.data)) {
            this.myRoomIds = res.data.map(r => r.id)
            res.data.forEach(r => {
              // 通过 websocket 通知后端为当前会话加入房间（后端会再次校验）
              this.$bus.$emit('sendGroupMessage', {type: 'join', roomId: r.id})
            })
            // 发送缓存在连接之前的待发消息
            if (this.groupSendQueue && this.groupSendQueue.length > 0) {
              this.groupSendQueue.forEach(msg => {
                try { this.groupClient.send(JSON.stringify(msg)) } catch(e) {}
              })
              this.groupSendQueue = []
            }
          }
        }).catch(()=>{})
      }
      this.groupClient.onmessage = (msg) => {
          if (msg.data) {
          let json = JSON.parse(msg.data)
            // 如果服务端返回 error 类型，统一提示并转发到子组件处理
            if (json && json.error) {
              this.$message.error(json.error)
              this.$bus.$emit('groupError', json)
              return
            }
          if (json.users) {
            // 如果包含 roomId，发专门事件给房间组件
            if (json.roomId) {
              this.$bus.$emit('groupUsersUpdateForRoom', {roomId: json.roomId, users: json.users})
            } else {
              // Hide admin users from UI by filtering them out
              this.groupUsers = json.users ? json.users.filter(u => u.role !== 'ADMIN') : []
              this.$bus.$emit('groupUsersUpdate', this.groupUsers)
            }
          }
          // 系统通知：被踢
          if (json.type && json.type === 'kicked') {
            this.$bus.$emit('groupKicked', json)
          }
          // 系统通知：收到入群邀请
          if (json.type && json.type === 'invite') {
            const roomId = json.roomId
            const roomName = json.roomName
            const inviter = json.inviter || {name: '对方'}
            // 如果已经在房间中，忽略邀请弹窗（避免重复加入）
            if (this.myRoomIds && this.myRoomIds.includes(Number(roomId))) {
              // already joined, ignore
              return
            }
            // 弹出确认对话框：接受则调用 accept 接口并通过 websocket 加入
            this.$confirm(`${inviter.name} 邀请您加入房间 ${roomName}`, '入群邀请', {
              confirmButtonText: '接受',
              cancelButtonText: '拒绝',
              type: 'info'
            }).then(() => {
              // 接受邀请，调用后端 accept 接口
              request.post('/imRoom/' + roomId + '/accept').then(res => {
                if (res.code === '0') {
                  this.$message.success('已加入房间')
                  // 更新本地已加入房间列表并通过 websocket 通知当前会话加入房间
                  const idNum = Number(roomId)
                  if (!this.myRoomIds.includes(idNum)) this.myRoomIds.push(idNum)
                  // Fetch latest room list and broadcast to update ImGoup UI
                  request.get('/imRoom/my').then(r => {
                    if (r.code === '0') {
                      this.myRoomIds = r.data.map(rr => Number(rr.id))
                      this.$bus.$emit('groupRoomsUpdated', r.data)
                      console.info('Layout: refreshed myRooms after accept', this.myRoomIds)
                    }
                  }).catch(()=>{})
                  this.$bus.$emit('sendGroupMessage', {type: 'join', roomId: idNum})
                } else {
                  this.$message.error(res.msg)
                }
              }).catch(()=>{this.$message.error('加入失败')})
            }).catch(()=>{
              // 拒绝，忽略
            })
          }
          // 系统公告通知
          if (json.type && json.type === 'notice') {
            this.$notify({
              title: '新公告',
              message: json.content,
              type: 'info',
              duration: 5000,
              position: 'bottom-right'
            });
            this.$bus.$emit('newNotice');
            // 重新计算未读数
            this.getNoticeUnReadCount();
          }
          if (json.name && json.content) { // 聊天消息
            console.log('Received group message', json)
            console.log('Current route:', this.$route.path)
            if (this.$route.path === '/imGroup') {
              this.$bus.$emit('groupMessage', json)
            } else {
              this.groupUnReadCount = (this.groupUnReadCount || 0) + 1
              console.log('Unread count updated:', this.groupUnReadCount)
            }
          }
        }
      }
    },
    logout() {
      localStorage.removeItem("user");
      this.$router.push("/login");
    }
  },

  beforeDestroy() {
    if (this.client) {
      this.client.close()
    }
    if (this.groupClient) {
      this.groupClient.close()
    }
    this.$bus.$off('updateAvatar')
    this.$bus.$off('updateUnReadCount')
    this.$bus.$off('requestGroupData')
    this.$bus.$off('sendGroupMessage')
    this.$bus.$off('joinedRoom')
    this.$bus.$off('updateNoticeUnReadCount')
  }

}
</script>

<style scoped>
.el-menu{
  border-right: none !important;
}
.main-content {
  padding: 30px;
  background: 
    linear-gradient(rgba(255, 255, 255, 0.35), rgba(255, 255, 255, 0.35)),
    url('~@/assets/hua.jpg') center/cover no-repeat fixed;
  min-height: calc(100vh - 60px);
}

.header {
  display: flex;
  height: 60px;
  line-height: 60px;
  background: linear-gradient(180deg, rgba(255, 253, 245, 0.85), rgba(250, 235, 215, 0.75));
  backdrop-filter: blur(20px);
  /*background: #525f7f;*/
  border-bottom: 1px solid rgba(255, 255, 255, 0.8);
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.05), inset 0 -1px 2px rgba(255, 255, 255, 0.6);
}
.header-left {
  width: 280px;
  display: flex;
  align-items: center;
  padding-left: 30px;
}
.header-left img, .header-dropdown img {
  width: 40px;
  height: 40px;
  border-radius: 8px;
}
.header-left .title {
  flex: 1;
  color: #505050;
  cursor: pointer;
  margin-left: 10px;
  font-size: 20px;
  font-weight: bold;
}
.header-center {
  flex: 1;
}
.header-right {
  width: 200px;
  padding-right: 20px;
  text-align: right;
}
.header-dropdown {
  display: flex;
  align-items: center;
  justify-content: right;
}
.el-dropdown-menu {
  width: 100px !important;
  text-align: center !important;
}

/* Menu item hover/active effects for jelly theme */
:deep(.el-menu-item), :deep(.el-submenu__title) {
  font-size: 16px !important;
  font-weight: bold !important;
  color: #2F1B0C !important;
}

:deep(.el-menu-item i), :deep(.el-submenu__title i) {
  color: #2F1B0C !important;
  font-weight: bold !important;
}

:deep(.el-menu-item:hover), :deep(.el-submenu__title:hover) {
  background-color: rgba(255, 255, 255, 0.4) !important;
}
:deep(.el-menu-item.is-active) {
  background-color: rgba(255, 255, 255, 0.6) !important;
  color: #A0522D !important;
}
</style>
