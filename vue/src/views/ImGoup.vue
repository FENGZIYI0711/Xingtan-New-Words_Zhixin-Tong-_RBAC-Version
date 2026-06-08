<template>
  <div>
    <div class="main-body-content">
      <div style="display: flex; align-items: flex-start">
        <!-- Left Sidebar -->
        <div style="width: 200px; border: none; box-shadow: 0 4px 12px rgba(0,0,0,0.1); background-color: #FFF8F0; border-radius: 15px; height: calc(50vh + 125px); display: flex; flex-direction: column; overflow: hidden;">
          <!-- Rooms Section -->
          <div style="padding: 10px; border-bottom: 1px solid #FFE4C4; background: linear-gradient(to bottom, #FFE4C4, #FFDAB9); color: #5D4037; display: flex; justify-content: space-between; align-items: center;">
            <span style="font-weight: bold">房间</span>
            <div style="display:flex; gap:5px;">
               <i class="el-icon-plus" style="cursor: pointer" @click="createDialog = true" title="新建"></i>
               <i class="el-icon-search" style="cursor: pointer" @click="openJoinByNoDialog" title="加入"></i>
            </div>
          </div>
          <div class="user-list-box" style="flex: 1; overflow-y: auto;">
             <div v-if="(!rooms || rooms.length === 0)" style="padding: 12px; color: #999; font-size: 12px;">暂无房间</div>
             <div class="user-list-item" v-for="room in rooms" :key="room.id" @click="selectRoom(room)" 
                  :style="{ 'background-color': Number(room.id) === currentRoomId ? '#FFEFD5' : 'transparent', 'cursor': 'pointer' }">
                <div style="position: relative; margin-right: 8px;">
                  <i class="el-icon-menu" style="color: #FFB74D"></i>
                  <span v-if="unreadCounts[room.id]" style="position: absolute; top: -8px; right: -8px; background-color: #FF7043; color: white; border-radius: 10px; padding: 0 4px; font-size: 10px; line-height: 14px; min-width: 14px; text-align: center;">{{ unreadCounts[room.id] > 99 ? '99+' : unreadCounts[room.id] }}</span>
                </div>
                <div style="flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 500; display:flex; align-items:center;">
                  <span style="flex:1; color: #5D4037;">{{ room.name }}</span>
                </div>
             </div>
          </div>
          
          <!-- Members Section -->
          <div style="padding: 10px; border-top: 1px solid #FFE4C4; border-bottom: 1px solid #FFE4C4; background: linear-gradient(to bottom, #FFE4C4, #FFDAB9); color: #5D4037; display: flex; justify-content: space-between; align-items: center;">
            <span style="font-weight: bold">成员 ({{ users.length }})</span>
            <i class="el-icon-plus" style="cursor: pointer; color: #E65100" @click="openInviteDialog" v-if="currentRoom" title="邀请"></i>
          </div>
          <div class="user-list-box" style="flex: 1; overflow-y: auto;">
             <div class="user-list-item" v-for="(item, index) in users" :key="index" style="justify-content: space-between;">
                <div style="display:flex; align-items:center; overflow: hidden;">
                  <img :src="item.avatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" style="width: 30px; height: 30px; border-radius: 50%">
                  <span style="margin-left: 10px; font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #5D4037;">
                    {{ item.name }} <span v-if="item.id === user.id">（我）</span>
                  </span>
                </div>
                <div style="display:flex; align-items:center;">
                   <el-tag size="mini" v-if="currentRoom && currentRoom.ownerId === item.id" style="margin-right: 5px; transform: scale(0.8);" type="warning">房主</el-tag>
                   <el-button type="text" size="mini" v-if="currentRoom && user.id === currentRoom.ownerId && item.id !== currentRoom.ownerId" 
                      style="color: #F56C6C" @click.stop="kickUser(item)">踢出</el-button>
                </div>
             </div>
          </div>
        </div>

        <!-- Right Chat Area -->
        <div style="width: 50%; border: none; box-shadow: 0 4px 12px rgba(0,0,0,0.1); border-radius: 15px; background-color: #FFF8F0; margin: 0 10px; overflow: hidden;">
          <!-- Header -->
          <div style="padding: 0 20px; height: 60px; line-height: 60px; border-bottom: 1px solid #FFE4C4; color: #5D4037; background: linear-gradient(to bottom, #FFE4C4, #FFDAB9); display: flex; justify-content: space-between; align-items: center;">
            <div style="font-weight: bold; flex: 1; text-align: center;">
              {{ currentRoom ? currentRoom.name : '请选择房间' }}
            </div>
            <div v-if="currentRoom" style="display:flex; align-items:center; gap: 10px;">
               <el-tooltip content="复制群号" placement="top" v-if="currentRoom.roomNo">
                 <i class="el-icon-document-copy" style="cursor:pointer; font-size: 18px;" @click="copyRoomNo"></i>
               </el-tooltip>
               <el-dropdown trigger="click" @command="handleCommand">
                  <i class="el-icon-more" style="cursor: pointer; font-size: 20px;"></i>
                  <el-dropdown-menu slot="dropdown">
                    <el-dropdown-item command="openBackgroundSettings" icon="el-icon-picture-outline">设置聊天背景</el-dropdown-item>
                    <el-dropdown-item command="leave" icon="el-icon-switch-button">离开房间</el-dropdown-item>
                    <el-dropdown-item command="delete" icon="el-icon-delete" style="color: #F56C6C" v-if="user.id === currentRoom.ownerId">删除房间</el-dropdown-item>
                  </el-dropdown-menu>
               </el-dropdown>
            </div>
          </div>

          <!-- Message Box -->
          <div class="im-message-box" :style="{ backgroundImage: `url('${currentBackground}')`, backgroundSize: 'cover', backgroundRepeat: 'no-repeat', backgroundPosition: 'center' }">
            <div v-for="(item, index) in messages" :key="item.id">
              <div style="text-align: center; margin: 15px 0;" v-if="index === 0 || new Date(item.time).getTime() - new Date(messages[index-1].time).getTime() > 5 * 60 * 1000"><span style="background-color: #F2E6D8; color: #8D6E63; padding: 4px 12px; border-radius: 12px; font-size: 12px; box-shadow: 0 1px 2px rgba(0,0,0,0.05);">{{ item.time }}</span></div>
              <!--  右边的气泡 -->
              <div style="display: flex; flex-direction: row-reverse; align-items: flex-start" v-if="item.name === user.name">
                <img :src="item.avatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" alt="" style="width: 40px; height: 40px; border-radius: 50%; margin-left: 10px; cursor: pointer" @click="viewUserInfo(item.name)">
                <div class="im-message im-message-right" v-html="item.content" v-if="item.type === 'text'"></div>
                <div class="im-message" style="padding: 0" v-if="item.type === 'img'">
                  <el-image style="width: 100px" :src="item.content" alt="" :preview-src-list=[item.content] @load="scrollToBottom"></el-image>
                </div>
                <div class="im-message im-message-download" v-if="item.type === 'file'"
                    @click="download(item.content)">
                  <div><i class="el-icon-folder-opened"></i>
                    <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                  </div>
                </div>
              </div>

              <!--  左边的气泡 -->
              <div style="display: flex; align-items: flex-start" v-else>
                <img :src="item.avatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" alt="" style="width: 40px; height: 40px; border-radius: 50%; margin-right: 10px; cursor: pointer" @click="viewUserInfo(item.name)">
                <div style="width: 100%">
                  <div style="color: #888; font-size: 12px; width: 50%">{{ item.name }}</div>
                  <div class="im-message im-message-left" v-html="item.content"  v-if="item.type === 'text'"></div>
                  <div class="im-message" style="padding: 0" v-if="item.type === 'img'">
                    <el-image style="width: 100px" :src="item.content" alt=""
                              :preview-src-list=[item.content]
                              @load="scrollToBottom"></el-image>
                  </div>
                  <div class="im-message im-message-download" v-if="item.type === 'file'"
                       @click="download(item.content)">
                    <div><i class="el-icon-folder-opened"></i>
                      <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 输入区域 -->
          <div style="padding: 10px 5px; border-top: 1px solid #FFE4C4; background-color: #FFF8F0; display: flex; align-items: center; width: 100%;">
            <el-popover placement="top" width="300" trigger="click">
              <div class="emoji-box">
                <span v-for="(item, index) in emojis" :key="index"
                      style="margin-right: 5px; font-size: 20px; cursor: pointer" v-html="item"
                      @click="clickEmoji(item)"></span>
              </div>
              <i slot="reference" class="fa fa-smile-o" style="font-size: 22px; color: #666;"></i>
            </el-popover>
            <div style="margin-left: 5px">
              <el-upload :action="config.baseUrl + '/files/upload'" :show-file-list="false" :on-success="handleFile">
                <i class="fa fa-folder-open-o" style="font-size: 20px; color: #666;"></i>
              </el-upload>
            </div>
            <div id="im-content" contenteditable @keydown="handleKeydown" style="flex: 1; background-color: #fff; margin: 0 5px; padding: 10px; border: 1px solid #ddd; border-radius: 2px; outline: none; font-size: 14px;"></div>
            <el-button type="primary" @click="send" style="border: none">发送</el-button>
          </div>
        </div>
        <!--  中间部分结束  -->
      </div>
      <el-dialog title="用户资料" :visible.sync="dialogVisible" width="400px" center>
        <div style="display: flex; flex-direction: column; align-items: center; margin-bottom: 20px;">
          <el-avatar :size="80" :src="viewUser.avatar" style="margin-bottom: 10px; border: 2px solid #eee;"></el-avatar>
          <div style="font-size: 18px; font-weight: bold; margin-bottom: 5px;">{{ viewUser.name }}</div>
          <el-tag size="small" effect="dark" :type="viewUser.role === 'ADMIN' ? 'danger' : (viewUser.role === 'TEACHER' ? 'success' : 'primary')">
            {{ viewUser.role === 'ADMIN' ? '管理员' : (viewUser.role === 'TEACHER' ? '教师' : '学生') }}
          </el-tag>
        </div>
        
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="性别" v-if="viewUser.sex">
            <i class="el-icon-male" v-if="viewUser.sex === '男'" style="color: #409EFF"></i>
            <i class="el-icon-female" v-else style="color: #F56C6C"></i>
            {{ viewUser.sex }}
          </el-descriptions-item>
          <el-descriptions-item label="年龄" v-if="viewUser.age">{{ viewUser.age }}岁</el-descriptions-item>
          <el-descriptions-item label="电话" v-if="viewUser.phone">{{ viewUser.phone }}</el-descriptions-item>
          <el-descriptions-item label="邮箱" v-if="viewUser.email">{{ viewUser.email }}</el-descriptions-item>
          
          <el-descriptions-item label="学号" v-if="viewUser.role === 'STUDENT' && viewUser.studentId">{{ viewUser.studentId }}</el-descriptions-item>
          <el-descriptions-item label="班级" v-if="viewUser.role === 'STUDENT' && viewUser.className">{{ viewUser.className }}</el-descriptions-item>
          
          <el-descriptions-item label="办公地点" v-if="viewUser.role === 'TEACHER' && viewUser.officeLocation">{{ viewUser.officeLocation }}</el-descriptions-item>
        </el-descriptions>
      </el-dialog>
      <el-dialog title="新建房间" :visible.sync="createDialog" width="400px" center>
        <el-form :model="newRoom" label-width="80px">
          <el-form-item label="房间名">
            <el-input v-model="newRoom.name"></el-input>
          </el-form-item>
          <el-form-item label="私有">
            <el-switch v-model="newRoom.isPrivate"></el-switch>
          </el-form-item>
          <el-form-item label="inviteCode" v-if="newRoom.isPrivate">
            <el-input v-model="newRoom.inviteCode"></el-input>
          </el-form-item>
        </el-form>
        <div slot="footer" class="dialog-footer">
          <el-button @click="createDialog = false">取消</el-button>
          <el-button type="primary" @click="createRoom">创建</el-button>
        </div>
      </el-dialog>
      <el-dialog title="按群号加入" :visible.sync="joinByNoDialog" width="420px" center>
        <div style="display:flex; flex-direction:column; gap:8px;">
          <el-input v-model="joinRoomNoInput" placeholder="请输入9位群号"></el-input>
          <div style="display:flex; gap:8px;">
            <el-button type="primary" size="small" @click="checkRoomByNo">查询</el-button>
            <el-button type="success" size="small" @click="joinByRoomNo" :disabled="!joinRoomPreview">申请加入</el-button>
          </div>
          <div v-if="joinRoomPreview" style="padding:8px; background:#f6f6f6; border-radius:6px">
            <div style="font-weight:bold">{{ joinRoomPreview.name }}</div>
            <div v-if="joinRoomPreview.isPrivate" style="color:#f56c6c">私有房间，需要 inviteCode 加入</div>
            <el-input type="textarea" v-model="joinReason" placeholder="请输入申请理由（选填）" :rows="2" style="margin-top: 8px;"></el-input>
          </div>
        </div>
      </el-dialog>
      <el-dialog :title="'邀请好友' + (currentRoom ? ' - ' + currentRoom.name : '')" :visible.sync="inviteDialog" width="500px" center :close-on-click-modal="false">
        <div>
          <el-select v-model="selectedInvitees" multiple filterable placeholder="请选择好友" style="width: 100%">
            <el-option v-for="item in inviteCandidates" :key="item.id" :label="item.name + (item.role ? ' ('+item.role+')' : '')" :value="item.id"></el-option>
          </el-select>
        </div>
        <div slot="footer" class="dialog-footer">
          <el-button @click="inviteDialog = false">取消</el-button>
          <el-button type="primary" @click="sendInvites">发送邀请</el-button>
        </div>
      </el-dialog>
      <el-dialog title="设置聊天背景" :visible.sync="bgDialogVisible" width="400px" append-to-body>
        <div style="display: flex; flex-direction: column; align-items: center; padding: 10px;">
            <div style="width: 100%; height: 200px; border-radius: 12px; overflow: hidden; border: 1px solid #eee; margin-bottom: 20px; background-color: #f5f7fa; display: flex; align-items: center; justify-content: center; position: relative;">
              <img v-if="currentBackground" :src="currentBackground" style="width: 100%; height: 100%; object-fit: cover;">
                <div v-else style="color: #909399; font-size: 14px; display: flex; flex-direction: column; align-items: center;">
                    <i class="el-icon-picture-outline" style="font-size: 30px; margin-bottom: 10px;"></i>
                    <span>当前为默认背景</span>
                </div>
            </div>
            
            <div style="display: flex; justify-content: center; width: 100%;">
                <el-upload :action="config.baseUrl + '/files/upload'" :show-file-list="false" :on-success="handleBackgroundUpload" style="margin-right: 15px">
                    <el-button type="primary" icon="el-icon-upload2" round>上传新背景</el-button>
                </el-upload>
                <el-button type="danger" icon="el-icon-delete" plain round @click="clearBackground" :disabled="!currentBackground">恢复默认</el-button>
            </div>
        </div>
      </el-dialog>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import config from "@/config";
import emojis from "@/assets/emoji";

export default {
  data() {
    return {
      config,
      user: {},
      permission: [],
      emojis: [],
      messages: [],
      users: [],
      dialogVisible: false,
      viewUser: {},
      inviteDialog: false,
      inviteCandidates: [],
      selectedInvitees: [],
      allUsers: [],
      onlineUsersCache: []
      ,rooms: [],
      myRoomIds: [],
      currentRoomId: null,
      currentRoom: null,
      createDialog: false,
      bgDialogVisible: false,
      newRoom: {name: '', isPrivate: false, inviteCode: ''},
      currentBackground: '',
      joinByNoDialog: false,
      joinRoomNoInput: '',
      joinReason: '',
      joinRoomPreview: null,
      defaultAvatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png',
      unreadCounts: {}
    }
  },
  // 页面加载的时候，做一些事情，在created里面
  mounted() {
    this.emojis = emojis.split(',')
    this.user = JSON.parse(localStorage.getItem('user') || "{}")
    console.info('ImGoup mounted, user:', this.user)

    // 获取所有用户
    request.get('/user').then(res => {
      this.allUsers = res.data
      this.enrichUsersAvatar()
    })

    // 监听在线用户更新
    this.$bus.$on('groupUsersUpdate', (users) => {
      // 缓存全局在线用户列表，用于补充头像信息
      this.onlineUsersCache = users || []
      this.enrichUsersAvatar()
    })

    // 监听群组消息
    this.$bus.$on('groupMessage', (json) => {
      // 仅在消息所属房间等于当前房间时展示
      if (!json.roomId || json.roomId === this.currentRoomId) {
        this.messages.push(json)
        this.scrollToBottom()
        // 当前房间收到消息，标记已读
        this.updateRead()
      } else {
        // 其他房间收到消息，增加未读数
        if (json.roomId) {
          this.$set(this.unreadCounts, json.roomId, (this.unreadCounts[json.roomId] || 0) + 1)
        }
      }
    })

    // 监听服务端通过 websocket 返回的错误消息
    this.$bus.$on('groupError', (json) => {
      if (json && json.error) {
        // 当当前选中的房间就是该roomId时，提示并退出
        if (json.error === 'not_member' && json.roomId && json.roomId === this.currentRoomId) {
          this.$message.error('无法发送/接收该房间的消息：您不是该房间成员或已被移出')
          this.currentRoomId = null
          this.currentRoom = null
          this.messages = []
          this.loadRooms()
            // in case an external page set a pending selection (race protection), handle it
            try {
              const pending = sessionStorage.getItem('pending_select_room')
              if (pending) {
                // let selectRoomById handler pick it, or manually trigger after slight delay
                setTimeout(() => {
                  this.$bus.$emit('selectRoomById', Number(pending))
                  try { sessionStorage.removeItem('pending_select_room') } catch(e) {}
                }, 80)
              }
            } catch (e) {}
          this.loadMyRooms()
        } else {
          this.$message.error(json.error)
        }
      }
    })

    // 监听被踢事件
    this.$bus.$on('groupKicked', (payload) => {
      if (payload && payload.roomId === this.currentRoomId) {
        this.$message.warning('您已被房主移出房间')
        this.currentRoomId = null
        this.currentRoom = null
        this.messages = []
        this.loadRooms()
      }
    })

    // 监听房间内在线用户更新（来自 Layout 的 websocket 消息，包含 roomId）
    this.$bus.$on('groupUsersUpdateForRoom', (payload) => {
      if (payload && payload.roomId === this.currentRoomId) {
        // payload.users 可能只包含 name/avatar；为精确操作我们更信任 HTTP /imRoom/{id}/members
        this.loadMembers()
      }
    })

    // 监听邀请结果等（可扩展）

    // 请求当前在线用户列表
    this.$bus.$emit('requestGroupData')

    // 监听 joinedRoom 事件，接受邀请/加入房间后刷新房间列表
    this.$bus.$on('joinedRoom', (roomId) => {
      try {
        // 刷新我的房间和列表
        this.loadMyRooms()
        this.loadRooms()
        // 若有 roomId，尝试抓取详细信息并插入到 rooms 列表以便立刻显示
        if (roomId) {
          request.get('/imRoom/' + roomId).then(r => {
            if (r && r.code === '0' && r.data) {
              if (!this.rooms) this.rooms = []
              const existing = this.rooms.find(rt => Number(rt.id) === Number(r.data.id))
              if (!existing) this.rooms.unshift(r.data)
              if (!this.myRoomIds) this.myRoomIds = []
              if (r.data.id && !this.myRoomIds.includes(Number(r.data.id))) this.myRoomIds.push(Number(r.data.id))
            }
          }).catch(()=>{})
        }
      } catch (e) {}
    })
          // if a pending selection exists in sessionStorage, select it now
          try {
            const pending = sessionStorage.getItem('pending_select_room')
            if (pending) {
              const id = Number(pending)
              const exists = this.rooms.find(rr => Number(rr.id) === id)
              if (exists) this.selectRoom(exists)
              sessionStorage.removeItem('pending_select_room')
            }
          } catch(e) {}

    // 监听 Layout 刷新房间数据通知
    this.$bus.$on('groupRoomsUpdated', (rooms) => {
      try {
        if (Array.isArray(rooms)) {
          this.rooms = rooms
          this.myRoomIds = rooms.map(r => Number(r.id))
        }
      } catch (e) {}
    })

    // 监听外部请求选中某个房间（例如接受邀请后自动跳转）
    this.$bus.$on('selectRoomById', (roomId) => {
      try {
        console.info('ImGoup: selectRoomById received', roomId)
        if (!roomId) return;
        // if we have the room in list, select it; otherwise fetch detail first
        const local = (this.rooms || []).find(r => Number(r.id) === Number(roomId));
        if (local) {
          this.selectRoom(local);
          return;
        }
        request.get('/imRoom/' + roomId).then(r => {
          if (r && r.code === '0') {
            const room = r.data;
            if (!this.rooms) this.rooms = [];
            // place the room at top if not present
            const exists = this.rooms.find(rr => Number(rr.id) === Number(room.id));
            if (!exists) this.rooms.unshift(room);
            this.selectRoom(room);
          }
        }).catch(()=>{})
      } catch (e) {}
    })

    // 加载聊天数据
    this.load()
    // 加载房间列表
    this.loadRooms()
    this.loadMyRooms()
    // 更新已读状态
    this.updateRead()
    this.loadUnreadCounts()

  },
  beforeDestroy() {
    this.updateRead()
    this.$bus.$off('groupUsersUpdate')
    this.$bus.$off('groupMessage')
    this.$bus.$off('groupUsersUpdateForRoom')
    this.$bus.$off('groupError')
    this.$bus.$off('groupRoomsUpdated')
    this.$bus.$off('joinedRoom')
  },
  computed: {
    teachers() {
      return this.users.filter(u => u.role === 'TEACHER')
    },
    students() {
      return this.users.filter(u => u.role === 'STUDENT')
    }
  },
  activated() {
    // 如果组件被 keep-alive 缓存并激活，刷新数据
    this.loadRooms()
    this.loadMyRooms()
    this.updateRead()
  },
  watch: {
    '$route'(to, from) {
      if (to.path === '/imGroup') {
        this.loadRooms()
        this.loadMyRooms()
        this.updateRead()
      }
    }
  },
  // 定义一些页面上控件出发的事件调用的方法
  methods: {
    loadUnreadCounts() {
      if (this.user.id) {
        request.get('/imGroup/unreadCounts/' + this.user.id).then(res => {
          if (res.code === '0' && res.data) {
            let counts = {}
            res.data.forEach(item => {
              counts[item.roomId] = item.unreadCount
            })
            this.unreadCounts = counts
          }
        })
      }
    },
    updateRead() {
      if (this.user.id && this.currentRoomId) {
        request.post('/imGroup/updateRead/' + this.currentRoomId + '/' + this.user.id).then(res => {
          // updated
          this.$set(this.unreadCounts, this.currentRoomId, 0)
        })
      }
    },
    openInviteDialog() {
      if (!this.currentRoomId) return this.$message.error('请先选择房间')
      // 候选用户：所有用户中剔除自己与已在房间的成员
      const memberIds = (this.users || []).map(u => u.id)
      this.inviteCandidates = this.allUsers.filter(u => u.id !== this.user.id && !memberIds.includes(u.id) && u.role !== 'ADMIN')
      this.selectedInvitees = []
      this.inviteDialog = true
    },
    sendInvites() {
      if (!this.currentRoomId) return this.$message.error('未选中房间')
      if (!Array.isArray(this.selectedInvitees) || this.selectedInvitees.length === 0) return this.$message.error('请选择要邀请的好友')
      const ids = this.selectedInvitees
      // 调用后端逐个发送邀请通知
      const promises = ids.map(id => request.post('/imRoom/' + this.currentRoomId + '/invite', { targetUserId: id }))
      Promise.all(promises).then(results => {
        this.$message.success('邀请已发送')
        this.inviteDialog = false
      }).catch((e) => { 
        console.error(e)
        let msg = e.message
        if (e.response && e.response.data) {
            // 尝试获取后端返回的错误信息，兼容标准Spring Boot错误结构
            msg = e.response.data.msg || e.response.data.message || e.response.data.error || JSON.stringify(e.response.data)
        }
        this.$message.error('发送失败: ' + msg) 
      })
    },
    download(file) {
      window.open(file)
    },
    handleFile(file) {
      let message = {name: this.user.name, content: file.data, avatar: this.user.avatar}
      let extName = file.data.substring(file.data.lastIndexOf('.') + 1)
      if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'tiff', 'svg', 'webp'].includes(extName)) {
        message.type = 'img'
      } else {
        message.type = 'file'
      }
      this.$bus.$emit('sendGroupMessage', message)
    },
    load() {
      if (!this.currentRoomId) return
      request.get('/imGroup/room/' + this.currentRoomId).then(res => {
        if (res.code === '0') {
          this.messages = res.data || []
          this.scrollToBottom()  // 滚动条滚动到最底部
          this.$message.success('已进入房间')
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    loadRooms() {
      console.info('Calling loadRooms /imRoom/my token:', JSON.parse(localStorage.getItem('user') || '{}').token)
      request.get('/imRoom/my').then(res => {
        console.info('/imRoom/my response', res);
        if (res.code === '0') {
          this.rooms = res.data || []
        } else {
          // 请求失败时打印信息
          console.warn('/imRoom/my 返回错误：', res)
        }
      }).catch(e => { console.error('请求 /imRoom/my 失败', e); this.$message.error('加载房间失败'); })
    },
    loadMyRooms() {
      console.info('Calling loadMyRooms /imRoom/my token:', JSON.parse(localStorage.getItem('user') || '{}').token)
      request.get('/imRoom/my').then(res => {
        console.info('/imRoom/my (loadMyRooms) response', res);
        if (res.code === '0') {
          this.myRoomIds = res.data.map(r => Number(r.id))
        }
      })
    },
    selectRoom(room) {
      const idNum = Number(room.id)
      if (this.currentRoomId === idNum) return
      this.currentRoomId = idNum
      this.currentRoom = room
      this.messages = [] // 切换房间时清空消息
      
      // 既然列表只显示已加入的房间，直接进入即可
      // 通知 WebSocket 加入（WebSocket 端也会二次校验）
      this.$bus.$emit('sendGroupMessage', {type: 'join', roomId: room.id})
      this.load()
      this.loadMembers()
      this.loadBackground()
      this.updateRead()
    },
    loadMembers() {
      if (!this.currentRoomId) return
      request.get('/imRoom/' + this.currentRoomId + '/members').then(res => {
        if (res.code === '0') {
          // Hide admin users from room member list in the UI
          let members = (res.data || []).filter(u => u.role !== 'ADMIN')
          this.users = members
          this.enrichUsersAvatar()
        }
      })
    },
    enrichUsersAvatar() {
      if (!this.users || this.users.length === 0) return
      this.users = this.users.map(m => {
        let online = this.onlineUsersCache.find(o => o.name === m.name)
        if (online && online.avatar) {
            m.avatar = online.avatar
        } else {
            // 使用 loose equality (==) 以兼容 string/number ID
            let u = this.allUsers.find(a => a.id == m.id)
            if (u && u.avatar) m.avatar = u.avatar
        }
        return m
      })
    },
    createRoom() {
      if (!this.newRoom.name) return this.$message.error('请输入房间名')
      console.info('createRoom called user:', this.user)
      request.post('/imRoom', this.newRoom).then(res => {
        console.log('createRoom response', res)
        if (res.code === '0') {
          this.createDialog = false
          // 添加到本地列表以便即时显示（即使 /imRoom/my 有延迟）
          const createdRoom = res.data
            if (createdRoom) {
            this.rooms = this.rooms || []
            // ensure dedup
            this.rooms = [createdRoom].concat(this.rooms.filter(r => r.id !== createdRoom.id))
            if (!this.myRoomIds) this.myRoomIds = []
            if (createdRoom.id && !this.myRoomIds.includes(Number(createdRoom.id))) this.myRoomIds.push(Number(createdRoom.id))
          }
          this.newRoom = {name: '', isPrivate: false, inviteCode: ''}
          // avoid overwriting the optimistic local rooms with server data until we verify
          this.loadMyRooms()
          // after loading myRooms, do an integrity check by hitting the debug endpoint (manual visual trace)
          if (createdRoom && createdRoom.id) {
            request.get('/imRoom/debug/checkRoomIntegrity/' + createdRoom.id).then(debugRes => {
              console.info('checkRoomIntegrity response', debugRes);
            }).catch(e => { console.warn('checkRoomIntegrity failed', e) })
          }
          this.$message.success('创建成功')
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    handleKeydown(e) {
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault()
        this.send()
      }
    },
    send() {
      let inputBox = document.getElementById('im-content')
      let content = inputBox.innerHTML
      if (!content) {
        this.$notify.error('请输入聊天内容')
        return
      }
      if (!this.currentRoomId) {
        this.$message.error('请先加入或选择房间')
        return
      }
      // 简单 sanitization：移除 script 标签并删除 on* 事件属性；若需更严格请引入 DOMPurify 或在服务端进行白名单过滤
      content = content.replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '');
      content = content.replace(/on\w+\s*=\s*"[^"]*"/gi, '');
      content = content.replace(/on\w+\s*=\s*'[^']*'/gi, '');
      let message = {name: this.user.name, content: content, avatar: this.user.avatar, type: 'text', roomId: this.currentRoomId}
      this.$bus.$emit('sendGroupMessage', message)
      inputBox.innerHTML = ''  // 清空输入框
    },
    // 房主操作：踢人
    kickUser(user) {
      if (!this.currentRoomId) return
      request.post('/imRoom/' + this.currentRoomId + '/kick', user.id).then(res => {
        if (res.code === '0') {
          this.$message.success('已踢出')
          this.loadMembers()
          // 通知 WebSocket 离开会话（可选）
          this.$bus.$emit('sendGroupMessage', {type: 'leave', roomId: this.currentRoomId})
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    // 房主删除房间
    deleteRoom() {
      if (!this.currentRoomId) return
      this.$confirm('确定要删除此房间吗？', '删除房间', {type: 'warning'}).then(() => {
        request.delete('/imRoom/' + this.currentRoomId).then(res => {
          if (res.code === '0') {
            this.$message.success('房间已删除')
            this.currentRoomId = null
            this.currentRoom = null
            this.loadRooms()
            this.messages = []
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(()=>{})
    },
    leaveRoomFront() {
      if (!this.currentRoomId) return
      request.post('/imRoom/' + this.currentRoomId + '/leave').then(res => {
        this.currentRoomId = null
        this.currentRoom = null
        this.messages = []
        this.loadRooms()
      })
    },
    clickEmoji(emoji) {
      document.getElementById('im-content').innerHTML += emoji
    },
    scrollToBottom() {
      this.$nextTick(() => {
        // 设置聊天滚动条到底部
        let imMessageBox = document.getElementsByClassName("im-message-box")[0]
        //设置滚动条到最底部
        imMessageBox.scrollTop = imMessageBox.scrollHeight
      })

    },
    viewUserInfo(name) {
      let user = this.allUsers.find(u => u.name === name);
      if (user) {
        this.viewUser = user;
        this.dialogVisible = true;
      }
    },
    handleBackgroundUpload(res) {
        if (res.code === '0') {
            this.currentBackground = res.data;
            this.saveBackground();
            this.$message.success('背景设置成功');
            this.bgDialogVisible = false;
        } else {
            this.$message.error(res.msg);
        }
    },
    clearBackground() {
        this.currentBackground = '';
        this.saveBackground();
        this.$message.success('背景已清除');
        this.bgDialogVisible = false;
    },
    saveBackground() {
        if (this.user.id && this.currentRoomId) {
            let key = 'chat_bg_group_' + this.user.id + '_' + this.currentRoomId;
            localStorage.setItem(key, this.currentBackground);
        }
    },
    loadBackground() {
        this.currentBackground = '';
        if (this.user.id && this.currentRoomId) {
            let key = 'chat_bg_group_' + this.user.id + '_' + this.currentRoomId;
            let bg = localStorage.getItem(key);
            if (bg) {
                this.currentBackground = bg;
            }
        }
    },
    handleCommand(command) {
      if (command === 'leave') {
        this.leaveRoomFront();
      } else if (command === 'delete') {
        this.deleteRoom();
      } else if (command === 'openBackgroundSettings') {
        this.bgDialogVisible = true;
      }
    },
    openJoinByNoDialog() {
      this.joinRoomNoInput = ''
      this.joinReason = ''
      this.joinRoomPreview = null
      this.joinByNoDialog = true
    },
    checkRoomByNo() {
      if (!this.joinRoomNoInput) return this.$message.error('请输入群号')
      request.get('/imRoom/byRoomNo/' + Number(this.joinRoomNoInput)).then(res => {
        if (res.code === '0') {
          this.joinRoomPreview = res.data
        } else {
          this.joinRoomPreview = null
          this.$message.error(res.msg || '未找到房间')
        }
      }).catch(() => { this.$message.error('查询失败') })
    },
    joinByRoomNo() {
      if (!this.joinRoomPreview) return this.$message.error('请先查询群号')
      // 改为申请加入
      request.post('/imRoom/' + this.joinRoomPreview.id + '/applyJoin', { reason: this.joinReason }).then(res => {
        if (res.code === '0') {
          this.$message.success('申请已发送，请等待房主同意')
          this.joinByNoDialog = false
        } else {
          this.$message.error(res.msg)
        }
      }).catch(() => { this.$message.error('申请失败') })
    },
    async copyText(text) {
      if (!text) return
      try {
        await navigator.clipboard.writeText(String(text))
        this.$message.success('已复制: ' + text)
      } catch(e) {
        const ta = document.createElement('textarea')
        ta.value = String(text)
        document.body.appendChild(ta)
        ta.select()
        document.execCommand('copy')
        document.body.removeChild(ta)
        this.$message.success('已复制: ' + text)
      }
    },
    copyRoomNo() {
      if (this.currentRoom && this.currentRoom.roomNo) {
        this.copyText(this.currentRoom.roomNo)
      }
    },
  }
}
</script>

<style scoped>
.im-message-box {
  height: 50vh;
  padding: 10px;
  overflow-y: auto;
  background-color: #FFFBF0;
}

.emoji-box {
  height: 200px;
  overflow-y: scroll;
  line-height: 30px;
}
.user-list-box {
  overflow-y: auto;
}
.im-message-box::-webkit-scrollbar, .emoji-box::-webkit-scrollbar, .user-list-box::-webkit-scrollbar {
  width: 4px;
}

.im-message-box::-webkit-scrollbar-thumb, .emoji-box::-webkit-scrollbar-thumb, .user-list-box::-webkit-scrollbar-thumb {
  border-radius: 10px;
  background: rgba(93, 64, 55, 0.2);
}

.im-message-box::-webkit-scrollbar-track, .emoji-box::-webkit-scrollbar-track, .user-list-box::-webkit-scrollbar-track {
  border-radius: 0;
  background: rgba(0, 0, 0, 0.05);
}

.im-message {
  font-size: 14px;
  padding: 12px;
  margin: 8px 0;
  border-radius: 15px;
  color: #5D4037;
  max-width: 50%;
  line-height: 20px;
  width: fit-content;
  box-shadow: 0 2px 5px rgba(0,0,0,0.05);
}

.im-message-left {
  background-color: #FFFFFF;
  border: 1px solid #F0E0D0;
  box-shadow: 0 4px 6px rgba(0,0,0,0.05), inset 0 -2px 2px rgba(0,0,0,0.02);
}

.im-message-right {
  background: linear-gradient(135deg, #FFD180 0%, #FFAB40 100%);
  color: #5D4037;
  border: none;
  box-shadow: 0 4px 6px rgba(0,0,0,0.1), inset 0 -2px 2px rgba(0,0,0,0.05), inset 0 2px 2px rgba(255,255,255,0.4);
}

.im-message-download {
  background-color: #FFF3E0;
  cursor: pointer;
  border: 1px solid #FFE0B2;
}

.user-list-item {
  display: flex;
  padding: 10px;
  align-items: center;
  border-bottom: 1px solid #FFE4C4;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.user-list-item:hover {
  background-color: #FFEFD5;
  transform: translateY(-1px);
}

.user-list-item:nth-last-child(1) {
  border: none;
}
</style>

/* 全局覆盖：让弹窗遮罩和对话框背景更透一些，便于看到后面的页面 */
/* 该样式不使用 scoped，以便覆盖 Element UI 全局类 */
<style>
.v-modal {
  background-color: rgba(0, 0, 0, 0.08) !important; /* 更加透明的遮罩 */
}
.el-dialog {
  background: rgba(255, 255, 255, 0.88) !important; /* 对话框更透明一点 */
  border-radius: 12px !important;
  overflow: hidden;
  box-shadow: 0 12px 40px rgba(0,0,0,0.08) !important;
}
.el-dialog__header,
.el-dialog__body {
  background: rgba(255, 255, 255, 0.88) !important; /* 标题和内容区保持一致的半透明 */
}
.el-dialog__wrapper .el-dialog .el-button[plain] {
  opacity: 0.95;
}
</style>