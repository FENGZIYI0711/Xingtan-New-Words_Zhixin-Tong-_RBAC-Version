<template>
  <div>
    <div class="main-body-content">
      <!-- Context Menu -->
      <div v-if="contextMenuVisible" class="context-menu" :style="{ top: contextMenuTop + 'px', left: contextMenuLeft + 'px' }">
        <div class="context-menu-item" v-if="selectedMessage && selectedMessage.type !== 'recall' && isRecallable(selectedMessage.time)" @click="handleRecall">撤回</div>
        <div class="context-menu-item" @click="handleDelete">删除</div>
      </div>
      <!-- Friend Context Menu -->
      <div v-if="friendContextMenuVisible" class="context-menu" :style="{ top: friendContextMenuTop + 'px', left: friendContextMenuLeft + 'px' }">
        <div class="context-menu-item" @click="handleDeleteFriend">删除好友</div>
      </div>
      <div style="display: flex; align-items: flex-start">
        <div style="width: 200px; border: none; box-shadow: 0 4px 12px rgba(0,0,0,0.1); background-color: #FFF8F0; border-radius: 15px; height: calc(50vh + 125px); display: flex; flex-direction: column; overflow: hidden;">
          <div style="padding: 10px; border-bottom: 1px solid #FFE4C4; background: linear-gradient(to bottom, #FFE4C4, #FFDAB9); color: #5D4037; display: flex; justify-content: space-between; align-items: center;">
              <span style="font-weight: bold; font-size: 14px;">好友列表</span>
              <el-button type="primary" icon="el-icon-plus" circle size="mini" @click="addFriendDialogVisible = true" title="添加好友" style="background-color: #FFB74D; border-color: #FFB74D; color: #5D4037;"></el-button>
          </div>
          <div style="padding: 10px; border-bottom: 1px solid #FFE4C4; color: #8D6E63; background-color: #FFF0E0; font-weight: bold;">教师</div>
          <div class="user-list-box" style="flex: 1; overflow-y: auto;">
            <div class="user-list-item" v-for="item in users.teacher" @click="selectToUser(item)" @contextmenu.prevent="showFriendContextMenu($event, item)">
              <img :src="item.avatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" style="width: 30px; height: 30px; border-radius: 50%">
              <span style="flex: 1; margin-left: 10px;" :style="{ color: item.role+ '_' + item.name === toUser ? '#E65100' : '#5D4037', fontWeight: item.role+ '_' + item.name === toUser ? 'bold' : 'normal' }">{{ item.name }}<span v-if="item.role + '_' + item.name === fromUser">（我）</span></span>
              <div class="user-list-item-badge" v-if="unRead?.[item.role + '_' + item.name]">{{ unRead?.[item.role + '_' + item.name] }}</div>
            </div>
          </div>
          <div style="padding: 10px; border-bottom: 1px solid #FFE4C4; color: #8D6E63; background-color: #FFF0E0; font-weight: bold;">学生</div>
          <div class="user-list-box" style="flex: 1; overflow-y: auto;">
            <div class="user-list-item" v-for="item in users.student" @click="selectToUser(item)" @contextmenu.prevent="showFriendContextMenu($event, item)">
              <img :src="item.avatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" style="width: 30px; height: 30px; border-radius: 50%">
              <span style="flex: 1; margin-left: 10px;" :style="{ color: item.role+ '_' + item.name === toUser ? '#E65100' : '#5D4037', fontWeight: item.role+ '_' + item.name === toUser ? 'bold' : 'normal' }">{{ item.name }}<span v-if="item.role + '_' + item.name === fromUser">（我）</span></span>
              <div class="user-list-item-badge" v-if="unRead?.[item.role + '_' + item.name]">{{ unRead?.[item.role + '_' + item.name] }}</div>
            </div>
          </div>
        </div>
        <!--  中间部分  -->
        <div style="width: 50%; border: none; box-shadow: 0 4px 12px rgba(0,0,0,0.1); border-radius: 15px; background-color: #FFF8F0; margin: 0 10px; overflow: hidden;">
          <div style="padding: 0 20px; height: 60px; line-height: 60px; border-bottom: 1px solid #FFE4C4; color: #5D4037; background: linear-gradient(to bottom, #FFE4C4, #FFDAB9); display: flex; justify-content: space-between; align-items: center;">
            <div style="flex: 1; text-align: center; font-weight: bold;">
              {{ toUser?.substring(toUser.indexOf('_') + 1) }}
            </div>
            <div v-if="toUser">
               <el-dropdown trigger="click" @command="handleChatCommand">
                  <i class="el-icon-more" style="cursor: pointer; font-size: 20px;"></i>
                  <el-dropdown-menu slot="dropdown">
                    <el-dropdown-item command="openBackgroundSettings">设置聊天背景</el-dropdown-item>
                  </el-dropdown-menu>
               </el-dropdown>
            </div>
          </div>
          <div class="im-message-box" :style="{ backgroundImage: currentBackground ? `url('${currentBackground}')` : 'none', backgroundSize: 'cover', backgroundRepeat: 'no-repeat', backgroundPosition: 'center' }">
            <div v-for="(item, index) in messages" :key="item.id">
              <div style="text-align: center; margin: 15px 0;" v-if="index === 0 || new Date(item.time).getTime() - new Date(messages[index-1].time).getTime() > 5 * 60 * 1000"><span style="background-color: #F2E6D8; color: #8D6E63; padding: 4px 12px; border-radius: 12px; font-size: 12px; box-shadow: 0 1px 2px rgba(0,0,0,0.05);">{{ item.time }}</span></div>
              <!--  右边的气泡 -->
              <div style="display: flex; flex-direction: row-reverse; align-items: flex-start"
                   v-if="item.fromuser === fromUser">
                <img :src="item.fromavatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" alt=""
                     style="width: 40px; height: 40px; border-radius: 50%; margin-left: 10px; cursor: pointer" @click="viewUserInfo(item.fromuser)">
                
                <div class="im-message im-message-right" v-html="item.content" v-if="item.type === 'text'" @contextmenu.prevent="showContextMenu($event, item)"></div>
                <div class="im-message" v-if="item.type === 'invite'" @contextmenu.prevent="showContextMenu($event, item)">
                  <div style="padding: 5px; background-color: #f0f9eb; border: 1px solid #e1f3d8; border-radius: 4px;">
                    <div style="font-weight: bold; margin-bottom: 5px; color: #67c23a">群聊邀请</div>
                      <div style="margin-bottom: 5px">邀请加入：{{ parseInvite(item.content).roomName }} <span v-if="parseInvite(item.content).roomNo">(#{{ parseInvite(item.content).roomNo }})</span></div>
                      <!-- 发出者侧：仅显示是否已被接受（invitee 是否在房间），否则标为已发送。避免使用本地 joinHistory (isEverJoined) 来推断被邀请人状态 -->
                      <span v-if="isUserInRoom(parseInvite(item.content).roomId, toUser)" style="color: #67c23a; font-size: 12px; margin-left: 5px;">已接受</span>
                      <span v-else style="color: #999; font-size: 12px; margin-left: 5px;">已发送</span>
                  </div>
                </div>
                <div class="im-message" style="padding: 0" v-if="item.type === 'img'" @contextmenu.prevent="showContextMenu($event, item)">
                  <!-- 注意  el-image 的load函数必须加上，否则无法触发滚动条到最底端 -->
                  <el-image style="width: 100px" :src="item.content" alt=""
                            :preview-src-list=[item.content] @load="scrollToBottom"></el-image>
                </div>
                <div class="im-message im-message-download" v-if="item.type === 'file'"
                     @click="download(item.content)" @contextmenu.prevent="showContextMenu($event, item)">
                  <div><i class="el-icon-folder-opened"></i>
                    <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                  </div>
                </div>
                <div class="im-message" v-if="item.type === 'recall'" style="background-color: #f0f0f0; color: #999; border: 1px solid #ddd;" @contextmenu.prevent="showContextMenu($event, item)">
                    {{ item.content }}
                </div>
              </div>

              <!--  左边的气泡 -->
              <div style="display: flex; align-items: flex-start" v-else>
                <img :src="item.fromavatar || defaultAvatar" @error="e => e.target.src = defaultAvatar" alt=""
                     style="width: 40px; height: 40px; border-radius: 50%; margin-right: 10px; cursor: pointer" @click="viewUserInfo(item.fromuser)">
                <div style="width: 100%">
                  <div style="color: #888; font-size: 12px; width: 50%">
                    {{ item.fromuser?.substring(item.fromuser.indexOf('_') + 1) }}
                  </div>
                  <div class="im-message im-message-left" v-html="item.content"
                       v-if="item.type === 'text'"></div>
                  <div class="im-message" v-if="item.type === 'invite'">
                    <div style="padding: 5px; background-color: #f0f9eb; border: 1px solid #e1f3d8; border-radius: 4px;">
                      <div style="font-weight: bold; margin-bottom: 5px; color: #67c23a">群聊邀请</div>
                      <div style="margin-bottom: 5px">邀请您加入：{{ parseInvite(item.content).roomName }}</div>
                      <el-button v-if="!isJoined(parseInvite(item.content).roomId) && !isEverJoined(parseInvite(item.content).roomId)" type="primary" size="mini" @click="acceptInvite(parseInvite(item.content).roomId, item.id)" :disabled="acceptedInvites[item.id]">接受</el-button>
                      <span v-else-if="isJoined(parseInvite(item.content).roomId)" style="color: #999; font-size: 12px; margin-left: 5px;">已加入</span>
                      <span v-else style="color: #999; font-size: 12px; margin-left: 5px;">曾加入</span>
                    </div>
                  </div>
                  <div class="im-message" v-if="item.type === 'apply_join'">
                    <div style="padding: 5px; background-color: #f0f9eb; border: 1px solid #e1f3d8; border-radius: 4px;">
                      <div style="font-weight: bold; margin-bottom: 5px; color: #e6a23c">入群申请</div>
                      <div style="margin-bottom: 5px">申请加入：{{ parseInvite(item.content).roomName }}</div>
                      <div style="margin-bottom: 5px; font-size: 12px; color: #666">申请人：{{ parseInvite(item.content).applicantName }}</div>
                      <div v-if="parseInvite(item.content).reason" style="margin-bottom: 5px; font-size: 12px; color: #666; font-style: italic;">理由：{{ parseInvite(item.content).reason }}</div>
                      
                      <el-button v-if="!isUserInRoom(parseInvite(item.content).roomId, item.fromuser) && !acceptedInvites[item.id]" type="primary" size="mini" @click="approveJoin(parseInvite(item.content).roomId, parseInvite(item.content).applicantId, item.id)">同意</el-button>
                      <span v-else style="color: #67c23a; font-size: 12px; margin-left: 5px;">已同意</span>
                    </div>
                </div>
                <div class="im-message" style="padding: 0" v-if="item.type === 'img'">
                    <!-- 注意  el-image 的load函数必须加上，否则无法触发滚动条到最底端 -->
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
                  <div class="im-message" v-if="item.type === 'recall'" style="background-color: #f0f0f0; color: #999; border: 1px solid #ddd;">
                    {{ item.content }}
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
                      @click="clickEmoji(item)">
                </span>
              </div>
              <i slot="reference" class="fa fa-smile-o" style="font-size: 22px; color: #666;"></i>
            </el-popover>
            <div style="margin-left: 5px">
              <el-upload :action="config.baseUrl + '/files/upload'" :show-file-list="false" :on-success="handleFile">
                <i class="fa fa-folder-open-o" style="font-size: 20px; color: #666;"></i>
              </el-upload>
            </div>
            <div id="im-content" contenteditable @keydown="handleKeydown"
                 style="flex: 1; background-color: #fff; margin: 0 5px; padding: 10px; border: 1px solid #ddd; border-radius: 2px; outline: none; font-size: 14px;"></div>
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
      <el-dialog title="添加好友" :visible.sync="addFriendDialogVisible" width="30%">
        <el-input v-model="addFriendId" placeholder="请输入学号/工号"></el-input>
        <span slot="footer" class="dialog-footer">
          <el-button @click="addFriendDialogVisible = false">取 消</el-button>
          <el-button type="primary" @click="addFriend">确 定</el-button>
        </span>
      </el-dialog>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import config from "@/config";
import emojis from "@/assets/emoji";

let client
export default {
  data() {
    return {
      config,
      user: {},
      permission: [],
      emojis: [],
      messages: [],
      users: {},
      fromUser: '',
      toUser: '',
      toAvatar: '',
      unRead: {},
      dialogVisible: false,
      bgDialogVisible: false,
      viewUser: {},
      myRoomIds: [],
      acceptedInvites: {},
      joinHistory: [],
      roomMembers: {},
      currentBackground: '',
      defaultAvatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png',
      contextMenuVisible: false,
      contextMenuTop: 0,
      contextMenuLeft: 0,
      selectedMessage: null,
      friendContextMenuVisible: false,
      friendContextMenuTop: 0,
      friendContextMenuLeft: 0,
      selectedFriend: null,
      addFriendDialogVisible: false,
      addFriendId: ''
    }
  },
  // 页面加载的时候，做一些事情，在created里面
  mounted() {
    this.emojis = emojis.split(',')
    this.user = JSON.parse(localStorage.getItem('user') || "{}")
    this.fromUser = this.user.role + '_' + this.user.name

    // 全局点击关闭右键菜单
    document.addEventListener('click', this.closeContextMenu)
    document.addEventListener('click', this.closeFriendContextMenu)

    // 获取我加入的群组
    request.get('/imRoom/my').then(res => {
      if (res.code === '0') {
        this.myRoomIds = res.data.map(r => Number(r.id))
        // 同步到历史记录，防止退出后状态丢失
        try {
          const key = 'joined_room_history_' + (this.user && this.user.id ? this.user.id : '');
          let history = this.joinHistory || [];
          let changed = false;
          this.myRoomIds.forEach(id => {
            if (!history.includes(id)) {
              history.push(id);
              changed = true;
            }
          });
          if (changed) {
            localStorage.setItem(key, JSON.stringify(history));
            this.joinHistory = history;
          }
        } catch (e) {}
      }
    })

    // 加载曾经加入过的房间历史（本地缓存，用于区分“曾加入”状态）
    try {
      const key = 'joined_room_history_' + (this.user && this.user.id ? this.user.id : '');
      const raw = localStorage.getItem(key)
      this.joinHistory = raw ? JSON.parse(raw) : []
    } catch (e) {
      this.joinHistory = []
    }

    client = new WebSocket(config.wsUrl + '/imserverSingle')
    client.onopen = () => {
      console.log('websocket open')
    }
    client.onclose = () => {  // 页面刷新的时候和后台websocket服务关闭的时候
      console.log('websocket close')
    }
    client.onmessage = (msg) => {
      if (msg.data) {
        let json = JSON.parse(msg.data)
        if (json.type === 'recall') {
             let existingMsg = this.messages.find(m => m.id === json.id);
             if (existingMsg) {
                 existingMsg.content = json.content;
                 existingMsg.type = json.type;
                 return;
             }
        }
        if (json.type === 'delete') {
             this.messages = this.messages.filter(m => m.id !== json.id);
             return;
        }
        if (json.content && (json.fromuser === this.fromUser && json.touser === this.toUser)
            || json.touser === this.fromUser && json.fromuser === this.toUser) {  // 聊天消息
          // Filter out system notification types from real-time messages
          if (!['apply_friend', 'apply_join', 'agree_friend', 'agree_join'].includes(json.type)) {
            this.messages.push(json)
            this.scrollToBottom()  // 滚动页面到最底部
          }
        }
        // 加载消息数字
        if (this.toUser === json.fromuser) {
          this.setUnReadNums()   // 清空正在聊天人的消息数字
        } else {
          this.loadUnReadNums()
        }
      }
    }

    // 加载聊天数据
    this.load()

    // 加载好友列表
    this.loadFriends()

  },
  beforeDestroy() {
    if (client) {
      client.close()
    }
    document.removeEventListener('click', this.closeContextMenu)
    document.removeEventListener('click', this.closeFriendContextMenu)
  },
  // 定义一些页面上控件出发的事件调用的方法
  methods: {
    load() {
      request.get('/imsingle?fromUser=' + this.fromUser + '&toUser=' + this.toUser).then(res => {
        if (res.code === '0') {
          // Filter out system notification types
          this.messages = res.data.filter(m => !['apply_friend', 'apply_join', 'agree_friend', 'agree_join'].includes(m.type))
          this.scrollToBottom()  // 滚动条滚动到最底部
          // Check invites
          this.messages.forEach(msg => {
            if (msg.type === 'invite' || msg.type === 'apply_join') {
               let content = this.parseInvite(msg.content);
               if (content.roomId) {
                   this.fetchRoomMembers(content.roomId);
               }
            }
          })
        } else {
          this.$notify.error(res.msg)
        }
        this.loadUnReadNums()
      })
    },
    setUnReadNums() {
      request.get('/imsingle?fromUser=' + this.fromUser + '&toUser=' + this.toUser).then(res => {
        this.loadUnReadNums()
      })
    },
    loadUnReadNums() {
      // 查询未读数量
      request.get('/imsingle/unReadNums?toUsername=' + this.fromUser).then(res => {
        this.unRead = res.data
        this.$bus.$emit('updateUnReadCount')
      })
    },
    handleKeydown(e) {
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault()
        this.send()
      }
    },
    send() {
      if (!this.toUser) {
        this.$notify.error('请选择聊天用户')
        return
      }
      if (client) {
        let message = this.getMessage('text')
        client.send(JSON.stringify(message))
      }
      document.getElementById('im-content').innerHTML = ''  // 清空输入框
    },
    selectToUser(item) {
      this.toUser = item.role + '_' + item.name
      this.toAvatar = item.avatar
      this.loadBackground()
      //查询聊天记录
      this.load()
    },
    handleChatCommand(command) {
        if (command === 'openBackgroundSettings') {
            this.bgDialogVisible = true;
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
        if (this.fromUser && this.toUser) {
            let key = 'chat_bg_' + this.fromUser + '_' + this.toUser;
            localStorage.setItem(key, this.currentBackground);
        }
    },
    loadBackground() {
        this.currentBackground = '';
        if (this.fromUser && this.toUser) {
            let key = 'chat_bg_' + this.fromUser + '_' + this.toUser;
            let bg = localStorage.getItem(key);
            if (bg) {
                this.currentBackground = bg;
            }
        }
    },
    download(file) {
      window.open(file)
    },
    getMessage(type) {
      let inputBox = document.getElementById('im-content')
      const content = inputBox.innerHTML
      if (!content && type === 'text') {
        this.$notify.error('请输入聊天内容')
        return
      }
      return {
        fromuser: this.fromUser,
        fromavatar: this.user.avatar,
        touser: this.toUser,
        toavatar: this.toAvatar,
        content: content,
        type: type
      }
    },
    handleFile(file) {
      if (client) {
        let message = this.getMessage('img')
        message.content = file.data
        let extName = file.data.substring(file.data.lastIndexOf('.') + 1)
        if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'tiff', 'svg', 'webp'].includes(extName)) {
          message.type = 'img'
        } else {
          message.type = 'file'
        }
        client.send(JSON.stringify(message))
      }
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
        console.log('触发滚动')
      })
    },
    viewUserInfo(roleName) {
      let name = roleName.substring(roleName.indexOf('_') + 1);
      let all = [...(this.users.teacher || []), ...(this.users.student || [])];
      let user = all.find(u => u.name === name);
      if (user) {
        this.viewUser = user;
        this.dialogVisible = true;
      }
    },
    fetchRoomMembers(roomId, force = false) {
        if (this.roomMembers[roomId] && !force) return;
        if (!this.roomMembers[roomId]) this.$set(this.roomMembers, roomId, []);
        request.get('/imRoom/' + roomId + '/members').then(res => {
            if (res.code === '0') {
                let members = res.data.map(u => u.role + '_' + u.name);
                this.$set(this.roomMembers, roomId, members);
            }
        })
    },
    isUserInRoom(roomId, userKey) {
        let members = this.roomMembers[roomId];
        return members && members.includes(userKey);
    },
    parseInvite(content) {
      try {
        return JSON.parse(content);
      } catch (e) {
        return {};
      }
    },
    acceptInvite(roomId, messageId) {
      if (!roomId) return this.$message.error('房间ID无效')
      if (messageId && this.acceptedInvites[messageId]) return; // 已处理
      if (messageId) this.$set(this.acceptedInvites, messageId, true)
      request.post('/imRoom/' + roomId + '/accept').then(res => {
        if (res.code === '0') {
          this.$message.success('加入成功');
          // 记录历史：曾经加入过该房间（leave 时不删除）
          try {
            const key = 'joined_room_history_' + (this.user && this.user.id ? this.user.id : '');
            const raw = localStorage.getItem(key)
            let history = raw ? JSON.parse(raw) : []
            if (!history.includes(roomId)) {
              history.push(roomId)
              localStorage.setItem(key, JSON.stringify(history))
            }
            this.joinHistory = history
          } catch (e) {}
          // 如果后端直接返回 myRooms 列表，则使用它更新本地 myRoomIds & rooms
          if (res.data && Array.isArray(res.data)) {
            try {
              this.myRoomIds = res.data.map(rr => Number(rr.id))
            } catch (e) {}
            // 告诉 Layout/ImGoup 其他组件更新房间
            this.$bus.$emit('joinedRoom', roomId)
            this.$bus.$emit('groupRoomsUpdated', res.data)
            // 自动跳转到群组页面并选中刚刚加入的房间
            try {
                // ensure we navigate to group page first, then refresh room list and select
                // set a pending select flag in case ImGoup hasn't mounted yet
                try { sessionStorage.setItem('pending_select_room', String(roomId)) } catch(e) {}
                this.$router.push('/imGroup').then(() => {
                  console.info('ImSingle: navigated to /imGroup; will select room', roomId)
                  // try to fetch updated myRooms to make sure Layout/ImGoup have the latest data
                  request.get('/imRoom/my').then(r => {
                    if (r.code === '0') {
                      try { this.myRoomIds = r.data.map(rr => Number(rr.id)) } catch(e){}
                      this.$bus.$emit('groupRoomsUpdated', r.data)
                    }
                  }).catch(()=>{})
                  // give ImGoup a moment to mount and bind listeners, then select the room
                  setTimeout(() => {
                    console.info('ImSingle: emitting selectRoomById', roomId)
                    this.$bus.$emit('selectRoomById', roomId)
                    try { sessionStorage.removeItem('pending_select_room') } catch(e) {}
                  }, 120)
                }).catch(() => {
                  // fallback: emit select anyway
                  setTimeout(() => { this.$bus.$emit('selectRoomById', roomId) }, 150)
                });
            } catch (e) {}
          } else {
            // fallback：刷新我已加入房间列表，避免重复或遗漏
            request.get('/imRoom/my').then(r => {
              if (r.code === '0') {
                this.myRoomIds = r.data.map(rr => Number(rr.id))
                this.$bus.$emit('groupRoomsUpdated', r.data)
              }
            }).catch(()=>{})
          }
        } else {
          this.$message.error(res.msg);
          if (messageId) this.$set(this.acceptedInvites, messageId, false)
        }
      }).catch(()=>{
        if (messageId) this.$set(this.acceptedInvites, messageId, false)
        this.$message.error('加入失败')
      });
    },
    approveJoin(roomId, applicantId, messageId) {
      if (!roomId || !applicantId) return;
      request.post('/imRoom/' + roomId + '/approveJoin', {
          applicantId: applicantId,
          messageId: messageId
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('已批准加入');
          this.$set(this.acceptedInvites, messageId, true);
          // 刷新成员列表缓存
          this.fetchRoomMembers(roomId, true);
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    isJoined(roomId) {
      return this.myRoomIds.includes(Number(roomId));
    },
    isEverJoined(roomId) {
      try {
        return this.joinHistory && this.joinHistory.includes(roomId)
      } catch (e) { return false }
    },
    isRecallable(time) {
      let now = new Date().getTime();
      let msgTime = new Date(time).getTime();
      return (now - msgTime) < 2 * 60 * 1000;
    },
    recallMessage(id) {
      this.$confirm('确定撤回这条消息吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post('/imsingle/recall/' + id).then(res => {
          if (res.code === '0') {
            this.$message.success('撤回成功');
          } else {
            this.$message.error(res.msg);
          }
        })
      }).catch(() => {});
    },
    showContextMenu(event, item) {
      this.selectedMessage = item;
      this.contextMenuVisible = true;
      this.contextMenuTop = event.clientY;
      this.contextMenuLeft = event.clientX;
    },
    closeContextMenu() {
      this.contextMenuVisible = false;
    },
    showFriendContextMenu(event, item) {
      this.selectedFriend = item;
      this.friendContextMenuVisible = true;
      this.friendContextMenuTop = event.clientY;
      this.friendContextMenuLeft = event.clientX;
    },
    closeFriendContextMenu() {
      this.friendContextMenuVisible = false;
    },
    handleDeleteFriend() {
      if (!this.selectedFriend) return;
      this.$confirm(`确定要删除好友 ${this.selectedFriend.name} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.delete('/friend/' + this.selectedFriend.id).then(res => {
          if (res.code === '0') {
            this.$message.success('删除成功');
            this.loadFriends(); // Reload list
            // If currently chatting with this friend, clear selection
            if (this.toUser === (this.selectedFriend.role + '_' + this.selectedFriend.name)) {
                this.toUser = '';
                this.messages = [];
            }
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    handleDelete() {
      if (!this.selectedMessage) return;
      this.$confirm('确定删除这条消息吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.delete('/imsingle/' + this.selectedMessage.id).then(res => {
          if (res.code === '0') {
            this.$message.success('删除成功');
            // 前端先移除，等待websocket确认（其实websocket也会发delete，双重保险）
            this.messages = this.messages.filter(m => m.id !== this.selectedMessage.id);
          } else {
            this.$message.error(res.msg);
          }
        })
      }).catch(() => {});
    },
    handleRecall() {
      if (!this.selectedMessage) return;
      this.recallMessage(this.selectedMessage.id);
    },
    addFriend() {
      if (!this.addFriendId) {
        this.$message.warning('请输入学号/工号');
        return;
      }
      request.post('/friend/add', { studentId: this.addFriendId }).then(res => {
        if (res.code === '0') {
          this.$message.success(res.data || '申请已发送');
          this.addFriendDialogVisible = false;
          this.addFriendId = '';
          // this.loadFriends(); // No need to reload friends as it is a request now
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    loadFriends() {
      request.get('/friend').then(res => {
        if (res.code === '0') {
          let friends = res.data;
          this.$set(this.users, 'teacher', friends.filter(v => v.role === 'TEACHER'));
          this.$set(this.users, 'student', friends.filter(v => v.role === 'STUDENT'));
        }
      });
    }
  }
}
</script>

<style scoped>
.context-menu {
  position: fixed;
  background-color: #FFF8F0;
  border: 1px solid #FFE4C4;
  box-shadow: 0 4px 12px 0 rgba(0, 0, 0, 0.1);
  z-index: 9999;
  border-radius: 12px;
  padding: 5px 0;
}
.context-menu-item {
  padding: 8px 16px;
  cursor: pointer;
  font-size: 14px;
  color: #5D4037;
}
.context-menu-item:hover {
  background-color: #FFEFD5;
  color: #E65100;
}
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

.user-list-item-badge {
  padding: 2px 6px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: white;
  background-color: #FF7043;
  box-shadow: 0 2px 4px rgba(255, 112, 67, 0.4);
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