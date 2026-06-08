<template>
  <div class="home-container">
    <!-- Header with Icon -->
    <div style="color: #5050bb; font-weight: bold; font-size: 20px; margin-bottom: 20px; display: flex; align-items: center;">
      <img src="@/assets/logo.png" alt="logo" style="width: 50px; height: 50px; margin-right: 15px; border-radius: 10px;">
      欢迎您 {{ user?.name || '游客' }}，这里是杏坛新语智课交流厅 ！
    </div>
    
    <div style="display: flex; gap: 20px;">
      <!-- 左侧：系统公告 (From Desktop File) -->
      <div style="flex: 1">
        <div style="margin-bottom: 15px; display: flex; align-items: center;">
          <div style="font-weight: bold; font-size: 18px; color: #344675; margin-right: 10px">系统公告</div>
          <el-button v-if="user.role === 'TEACHER' || user.role === 'ADMIN'" type="primary" icon="el-icon-plus" circle size="mini" @click="openNoticeDialog"></el-button>
        </div>
        
        <div class="notice-container">
          <el-collapse v-model="activeName" accordion class="custom-collapse" @change="handleCollapseChange">
            <!-- 正常公告数据 + 空状态默认公告（统一渲染为折叠项） -->
            <el-collapse-item
                v-for="(item, index) in getNoticeList"
                :key="item.id || `default-${index}`"
                :name="item.id || `default-${index}`"
                class="notice-item"
            >
              <template slot="title">
                <div class="notice-header" @contextmenu.prevent.stop="showContextMenu($event, item)">
                  <i class="header-icon el-icon-info"></i>
                  <span class="notice-title">
                    {{ item.name }}
                    <span v-if="!isRead(item.id)" style="color: #ff4d4f; font-size: 12px; margin-left: 8px; font-weight: 800; background: rgba(255,255,255,0.9); padding: 0 4px; border-radius: 4px;">NEW</span>
                  </span>
                  <span class="notice-time" v-if="item.time">{{ formatTime(item.time) }}</span>
                </div>
              </template>
              <div class="notice-content">
                <!-- 优化公告内容排版：分段、加粗标题、列表缩进 -->
                <div class="content-text" v-html="formatNoticeContent(item.content)"></div>
              </div>
            </el-collapse-item>
          </el-collapse>

          <!-- 真正的空状态（仅当无默认公告且无接口数据时显示） -->
          <div v-if="getNoticeList.length === 0" class="empty-notice">
            <i class="el-icon-bell" style="font-size: 48px; color: #c0c4cc;"></i>
            <p style="margin-top: 10px; color: rgba(0,0,0,0.71);">暂无系统公告</p>
          </div>
        </div>
      </div>
      
      <!-- 右侧：日历区域 (Keep Existing) -->
      <div style="flex: 1" class="right-panel">
        <!-- 日历组件 -->
        <div class="calendar-wrapper">
          <!-- 日历环 -->
          <div class="calendar-rings">
            <div class="ring" v-for="n in 6" :key="n"></div>
          </div>
          
          <div class="calendar-board">
            <!-- 头部：年份和月份 -->
            <div class="calendar-header-styled">
              <el-button 
                type="primary" 
                icon="el-icon-plus" 
                circle 
                size="medium"
                class="add-event-btn"
                @click="openAddEventDialog"
                title="添加日程"
              ></el-button>
              <div class="year-container">
                <div class="year-zodiac">{{ currentYearZodiac }}</div>
                <div class="year-number">{{ currentYear }}</div>
              </div>
              <div class="month-text">{{ currentMonth }}月</div>
              <div class="header-actions">
                <el-button type="text" icon="el-icon-arrow-left" @click="prevMonth"></el-button>
                <el-button type="text" icon="el-icon-arrow-right" @click="nextMonth"></el-button>
              </div>
            </div>

            <div class="calendar-content">
              <!-- 星期标题 -->
              <div class="calendar-weekdays-styled">
                <div v-for="day in weekdays" :key="day" class="weekday-styled">{{ day }}</div>
              </div>

              <!-- 日期网格 -->
              <div class="calendar-days-styled">
                <div
                  v-for="(day, index) in calendarDays"
                  :key="index"
                  :class="[
                    'day-cell',
                    {
                      'other-month': !day.isCurrentMonth,
                      'today': day.isToday,
                      'selected': day.isSelected,
                      'is-weekend': day.isWeekend
                    }
                  ]"
                  @click="selectDate(day)"
                >
                  <div class="day-content" :class="{ 'today-circle': day.isToday, 'selected-circle': day.isSelected && !day.isToday }">
                    <span class="day-num">{{ day.date.getDate() }}</span>
                    <span class="lunar-text">{{ day.lunarText }}</span>
                  </div>
                  
                  <!-- 状态徽标 -->
                  <div v-if="day.status" :class="['status-badge', day.status === '休' ? 'rest' : 'work']">
                    {{ day.status }}
                  </div>

                  <!-- 事件点 -->
                  <div v-if="day.hasEvent" class="event-dot-styled"></div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 事件列表 -->
        <el-card class="events-card" v-if="selectedDateEvents.length > 0" style="margin-top: 20px;">
          <template #header>
            <div class="card-header">
              <i class="el-icon-tickets"></i>
              <span>{{ selectedDate }} 的事件</span>
            </div>
          </template>
          <div class="events-list">
            <div v-for="event in selectedDateEvents" :key="event.id" class="event-item">
              <div class="event-content">
                <div class="event-title">{{ event.title }}</div>
                <div class="event-time">{{ event.time }}</div>
              </div>
              <el-button size="mini" type="danger" @click="removeEvent(event.id)">删除</el-button>
            </div>
          </div>
        </el-card>

        <!-- 添加事件弹窗 -->
        <el-dialog 
          title="添加事件" 
          :visible.sync="dialogVisible" 
          width="30%" 
          append-to-body 
          custom-class="event-dialog-glass"
          :close-on-click-modal="false"
        >
          <el-form :model="newEvent" label-width="60px">
            <el-form-item label="日期">
              <el-date-picker
                v-model="newEvent.date"
                type="date"
                placeholder="选择日期"
                value-format="yyyy-MM-dd"
                style="width: 100%"
                popper-class="date-picker-glass"
              ></el-date-picker>
            </el-form-item>
            <el-form-item label="标题">
              <el-input v-model="newEvent.title" placeholder="输入事件标题"></el-input>
            </el-form-item>
            <el-form-item label="时间">
              <el-time-picker
                v-model="newEvent.time"
                placeholder="选择时间"
                value-format="HH:mm"
                style="width: 100%"
                popper-class="time-picker-glass"
              ></el-time-picker>
            </el-form-item>
            <el-form-item>
              <div style="display: flex; gap: 10px;">
                <el-button @click="dialogVisible = false" style="flex: 1; border-radius: 25px;">取消</el-button>
                <el-button type="primary" @click="addEvent" style="flex: 1" class="dialog-footer-btn">添加事件</el-button>
              </div>
            </el-form-item>
          </el-form>
        </el-dialog>

        <!-- 添加公告弹窗 -->
        <el-dialog title="发布公告" :visible.sync="noticeDialogVisible" width="40%" append-to-body custom-class="event-dialog-glass">
          <el-form :model="newNotice" label-width="80px">
            <el-form-item label="标题">
              <el-input v-model="newNotice.name" placeholder="请输入公告标题"></el-input>
            </el-form-item>
            <el-form-item label="内容">
              <el-input type="textarea" v-model="newNotice.content" placeholder="请输入公告内容" :rows="4"></el-input>
            </el-form-item>
          </el-form>
          <div slot="footer" class="dialog-footer">
            <el-button @click="noticeDialogVisible = false" style="border-radius: 25px;">取 消</el-button>
            <el-button type="primary" @click="saveNotice" class="dialog-footer-btn">发 布</el-button>
          </div>
        </el-dialog>
      </div>
    </div>

    <!-- 右键菜单 -->
    <div v-show="contextMenuVisible" :style="{ top: contextMenuPosition.y + 'px', left: contextMenuPosition.x + 'px' }" class="context-menu">
      <div class="menu-item" @click="confirmDeleteNotice">
        <i class="el-icon-delete"></i> 删除公告
      </div>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import lunar from "lunar-javascript";

export default {
  name: "Home",
  data() {
    return {
      user: {},
      notices: [], // 原始公告数据
      activeName: '',
      currentDate: new Date(),
      selectedDate: null,
      events: {}, // 存储事件的对象，key为日期字符串，value为事件数组
      dialogVisible: false,
      newEvent: {
        date: '',
        title: '',
        time: ''
      },
      noticeDialogVisible: false,
      newNotice: {
        name: '',
        content: ''
      },
      weekdays: ['日', '一', '二', '三', '四', '五', '六'],
      contextMenuVisible: false,
      contextMenuPosition: { x: 0, y: 0 },
      selectedNoticeId: null,
      readNoticeIds: []
    };
  },
  computed: {
    currentYear() {
      return this.currentDate.getFullYear();
    },
    currentMonth() {
      return this.currentDate.getMonth() + 1;
    },
    calendarDays() {
      const year = this.currentDate.getFullYear();
      const month = this.currentDate.getMonth();
      const firstDay = new Date(year, month, 1);
      const lastDay = new Date(year, month + 1, 0);
      
      const days = [];
      
      // 上个月的日期
      const firstDayWeekday = firstDay.getDay();
      for (let i = firstDayWeekday - 1; i >= 0; i--) {
        const date = new Date(year, month, -i);
        days.push(this.createDayObject(date, false));
      }
      
      // 当月的日期
      for (let i = 1; i <= lastDay.getDate(); i++) {
        const date = new Date(year, month, i);
        days.push(this.createDayObject(date, true));
      }
      
      // 下个月的日期
      const remainingDays = 42 - days.length;
      for (let i = 1; i <= remainingDays; i++) {
        const date = new Date(year, month + 1, i);
        days.push(this.createDayObject(date, false));
      }
      
      return days;
    },
    selectedDateEvents() {
      if (!this.selectedDate) return [];
      return this.events[this.selectedDate] || [];
    },
    // 计算属性：处理公告列表（合并默认公告）
    currentYearZodiac() {
      // Use mid-year (June 1st) to determine the zodiac for the year label
      const solar = lunar.Solar.fromYmd(this.currentYear, 6, 1);
      const lunarDate = solar.getLunar();
      return lunarDate.getYearInGanZhi() + lunarDate.getYearShengXiao() + '年';
    },
    getNoticeList() {
      let list = [...this.notices];
      // 如果接口没有数据，添加默认公告
      if (list.length === 0) {
        list.push({
          id: 'default-1',
          name: '系统维护通知',
          content: '为了提供更好的服务，系统将于本周六凌晨 2:00 进行例行维护，预计耗时 2 小时。请提前保存好您的工作内容。',
          time: new Date().toISOString()
        });
        list.push({
          id: 'default-2',
          name: '新功能上线公告',
          content: '我们很高兴地通知您，新版日历功能已经上线！现在您可以更方便地管理您的日程安排。',
          time: new Date(Date.now() - 86400000).toISOString()
        });
      }
      return list;
    }
  },
  created() {
    this.loadUser();
    this.loadReadStatus();
    this.loadNotices();
    this.selectedDate = this.formatDate(new Date());
    this.$bus.$on('newNotice', this.loadNotices);
  },
  mounted() {
    document.addEventListener('click', this.closeContextMenu);
  },
  beforeDestroy() {
    document.removeEventListener('click', this.closeContextMenu);
    this.$bus.$off('newNotice', this.loadNotices);
  },
  methods: {
    loadUser() {
      let userStr = localStorage.getItem("user") || "{}";
      this.user = JSON.parse(userStr);
    },
    loadReadStatus() {
      if (this.user.id) {
        let key = 'read_notices_' + this.user.id;
        let stored = localStorage.getItem(key);
        if (stored) {
          this.readNoticeIds = JSON.parse(stored);
        }
      }
    },
    isRead(noticeId) {
      // 默认公告视为已读，或者不显示NEW
      if (String(noticeId).startsWith('default-')) return true;
      return this.readNoticeIds.includes(noticeId);
    },
    handleCollapseChange(activeName) {
      if (activeName) {
        // activeName is the ID of the expanded panel
        if (!this.isRead(activeName) && !String(activeName).startsWith('default-')) {
          this.readNoticeIds.push(activeName);
          if (this.user.id) {
            localStorage.setItem('read_notices_' + this.user.id, JSON.stringify(this.readNoticeIds));
          }
          this.updateUnReadCount();
        }
      }
    },
    updateUnReadCount() {
      let count = 0;
      this.notices.forEach(notice => {
        if (!this.isRead(notice.id)) {
          count++;
        }
      });
      this.$bus.$emit('updateNoticeUnReadCount', count);
    },
    loadNotices() {
      request.get("/notice").then(res => {
        if (res.code === '0') {
          this.notices = res.data;
          this.activeName = '';
          this.updateUnReadCount();
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    formatTime(time) {
      if (!time) return '';
      return time.split('T')[0];
    },
    // 格式化公告内容，支持简单的HTML标签或换行
    formatNoticeContent(content) {
      if (!content) return '';
      // 将换行符转换为 <br>
      return content.replace(/\n/g, '<br>');
    },
    createDayObject(date, isCurrentMonth) {
      const lunarDate = lunar.Lunar.fromDate(date);
      const dateStr = this.formatDate(date);
      const isToday = dateStr === this.formatDate(new Date());
      
      return {
        date: date,
        isCurrentMonth: isCurrentMonth,
        isToday: isToday,
        isSelected: dateStr === this.selectedDate,
        isWeekend: date.getDay() === 0 || date.getDay() === 6,
        lunarText: lunarDate.getDayInChinese(),
        status: this.getDayStatus(date),
        hasEvent: !!(this.events[dateStr] && this.events[dateStr].length > 0)
      };
    },
    getDayStatus(date) {
      // 这里可以添加判断工作日/休息日的逻辑
      // 简单示例：周末为休
      const day = date.getDay();
      if (day === 0 || day === 6) return '休';
      return '';
    },
    formatDate(date) {
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, '0');
      const day = String(date.getDate()).padStart(2, '0');
      return `${year}-${month}-${day}`;
    },
    prevMonth() {
      this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() - 1, 1);
    },
    nextMonth() {
      this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() + 1, 1);
    },
    selectDate(day) {
      this.selectedDate = this.formatDate(day.date);
      // 如果点击的是非当前月的日期，切换月份
      if (!day.isCurrentMonth) {
        this.currentDate = new Date(day.date.getFullYear(), day.date.getMonth(), 1);
      }
    },
    openAddEventDialog() {
      if (!this.selectedDate) {
        this.$message.warning('请先选择日期');
        return;
      }
      this.newEvent.date = this.selectedDate;
      this.newEvent.time = new Date().toTimeString().slice(0, 5); // 默认当前时间
      this.dialogVisible = true;
    },
    addEvent() {
      if (!this.newEvent.title) {
        this.$message.warning('请输入事件标题');
        return;
      }
      
      const dateStr = this.newEvent.date;
      if (!this.events[dateStr]) {
        this.$set(this.events, dateStr, []);
      }
      
      this.events[dateStr].push({
        id: Date.now(),
        title: this.newEvent.title,
        time: this.newEvent.time
      });
      
      // 按时间排序
      this.events[dateStr].sort((a, b) => a.time.localeCompare(b.time));
      
      this.dialogVisible = false;
      this.newEvent.title = '';
      this.$message.success('添加成功');
    },
    removeEvent(id) {
      if (!this.selectedDate) return;
      const list = this.events[this.selectedDate];
      const index = list.findIndex(e => e.id === id);
      if (index > -1) {
        list.splice(index, 1);
        this.$message.success('删除成功');
      }
    },
    openNoticeDialog() {
      this.newNotice = { name: '', content: '' };
      this.noticeDialogVisible = true;
    },
    saveNotice() {
      if (!this.newNotice.name || !this.newNotice.content) {
        this.$message.warning('请填写完整公告信息');
        return;
      }
      request.post('/notice', this.newNotice).then(res => {
        if (res.code === '0') {
          this.$message.success('发布成功');
          this.noticeDialogVisible = false;
          this.loadNotices();
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    showContextMenu(event, item) {
      // 仅教师或管理员可操作，且不能删除默认公告
      if ((this.user.role !== 'TEACHER' && this.user.role !== 'ADMIN') || String(item.id).startsWith('default-')) {
        return;
      }
      this.contextMenuVisible = true;
      this.contextMenuPosition = { x: event.clientX, y: event.clientY };
      this.selectedNoticeId = item.id;
    },
    closeContextMenu() {
      this.contextMenuVisible = false;
    },
    confirmDeleteNotice() {
      this.$confirm('确认删除该公告吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.delete('/notice/' + this.selectedNoticeId).then(res => {
          if (res.code === '0') {
            this.$message.success('删除成功');
            this.loadNotices();
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
      this.closeContextMenu();
    }
  }
};
</script>

<style scoped>
.home-container {
  min-height: calc(100vh - 120px);
}

/* 公告容器样式 */
.notice-container {
  background: rgba(255, 253, 245, 0.3);
  border-radius: 16px;
  padding: 20px;
  box-shadow: inset 0 0 20px rgba(255, 255, 255, 0.5), 0 4px 15px rgba(0, 0, 0, 0.05);
  height: 600px;
  overflow-y: auto;
  border: 1px solid rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(10px);
}

.notice-container::-webkit-scrollbar {
  width: 6px;
}
.notice-container::-webkit-scrollbar-thumb {
  background-color: #D2B48C;
  border-radius: 3px;
}
.notice-container::-webkit-scrollbar-track {
  background-color: rgba(255, 253, 245, 0.5);
}

/* 自定义折叠面板样式 */
.custom-collapse {
  border: none;
}

.notice-item {
  margin-bottom: 15px;
  border-radius: 12px;
  overflow: hidden;
  /* 果冻立体感：多重阴影 + 半透明边框 + 玻璃背景 */
  box-shadow: 
    5px 5px 10px rgba(163, 177, 198, 0.1), 
    -5px -5px 10px rgba(255, 255, 255, 0.5),
    inset 1px 1px 2px rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.6);
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(4px);
  transition: all 0.3s ease;
}

.notice-item:hover {
  transform: translateY(-3px);
  box-shadow: 
    8px 8px 15px rgba(163, 177, 198, 0.15), 
    -8px -8px 15px rgba(255, 255, 255, 0.6);
}

/* 公告头部样式 */
.notice-header {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  width: 100%;
  /* 浅色果冻渐变：浅杏色 -> 浅桃色 */
  background: linear-gradient(135deg, rgba(255, 245, 230, 0.9), rgba(255, 228, 196, 0.85));
  color: #8B4513;
  backdrop-filter: blur(5px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.5);
  /* 内阴影增加立体感 */
  box-shadow: inset 0 1px 2px rgba(255, 255, 255, 0.8), inset 0 -1px 2px rgba(0, 0, 0, 0.02);
}

.header-icon {
  color: #D2691E;
  margin-right: 10px;
  font-size: 18px;
  text-shadow: 1px 1px 2px rgba(255, 255, 255, 0.8);
}

.notice-title {
  flex: 1;
  font-weight: bold;
  font-size: 15px;
  text-shadow: 0 1px 0 rgba(255, 255, 255, 0.8);
}

.notice-time {
  font-size: 12px;
  color: #A0522D;
  background: rgba(255, 255, 255, 0.5);
  padding: 2px 10px;
  border-radius: 12px;
  box-shadow: inset 0 1px 3px rgba(0, 0, 0, 0.05);
}

/* 公告内容样式 */
.notice-content {
  padding: 20px;
  background: rgba(255, 255, 255, 0.4);
  border-left: 4px solid #DEB887;
  line-height: 1.6;
  color: #5e4b35;
  box-shadow: inset 0 2px 5px rgba(0, 0, 0, 0.02);
}

.content-text {
  white-space: pre-line;
  word-break: break-word;
}

/* 空状态样式 */
.empty-notice {
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

/* 覆盖 Element UI 默认样式 */
:deep(.el-collapse-item__header) {
  background: transparent !important;
  color: white !important;
  border-bottom: none !important;
  height: auto !important;
  line-height: normal !important;
}

:deep(.el-collapse-item__wrap) {
  background: transparent !important;
  border-bottom: none !important;
}

:deep(.el-collapse-item__content) {
  padding: 0 !important;
}

.el-collapse-item__header {
  color: #8B4513 !important;
}

/* --- 新日历样式 --- */
.calendar-wrapper {
  position: relative;
  padding-top: 20px;
}

/* 日历环 */
.calendar-rings {
  display: flex;
  justify-content: space-evenly;
  position: absolute;
  top: 0;
  left: 20px;
  right: 20px;
  z-index: 10;
}

.ring {
  width: 15px;
  height: 40px;
  background: linear-gradient(90deg, #dcdfe6, #909399, #dcdfe6);
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.2);
}

/* 日历板 */
.calendar-board {
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 10px 30px rgba(0,0,0,0.1);
  overflow: hidden;
  position: relative;
  padding: 20px;
  background-image: linear-gradient(to bottom, #fffcf5 0%, #fff 100%);
}

/* 日历头部 */
.calendar-header-styled {
  position: relative;
  padding: 10px 0 20px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 10px;
}

.add-event-btn {
  position: relative;
  z-index: 10;
  margin-top: 20px;
  background-color: #a0cfff;
  border-color: #a0cfff;
}

.add-event-btn:hover, .add-event-btn:focus {
  background-color: #79bbff;
  border-color: #79bbff;
}

.year-container {
  position: absolute;
  top: -5px;
  left: 50%;
  transform: translateX(-50%);
  text-align: center;
  z-index: 1;
}

.year-zodiac {
  font-family: "STKaiti", "KaiTi", "SimKai", "楷体", serif;
  color: #d93025;
  font-size: 32px;
  font-weight: bold;
  letter-spacing: 4px;
  margin-bottom: 0;
  position: relative;
  z-index: 2;
  text-shadow: 1px 1px 0 #fff;
}

.year-number {
  font-family: "STXingkai", "Xingkai SC", "Brush Script MT", cursive;
  font-size: 90px;
  color: #333;
  font-weight: normal;
  line-height: 1;
  opacity: 0.9;
}

.month-text {
  font-size: 36px;
  color: #333;
  text-align: right;
  font-family: "SimSun", serif; /* 宋体或类似衬线体 */
  font-weight: bold;
  padding-right: 20px;
}

.header-actions {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  display: flex;
  gap: 5px;
}

/* 星期栏 */
.calendar-weekdays-styled {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 10px;
}

.weekday-styled {
  text-align: center;
  color: #606266;
  font-size: 14px;
  padding: 10px 0;
}

/* 日期网格 */
.calendar-days-styled {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  row-gap: 15px;
}

.day-cell {
  position: relative;
  height: 60px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.day-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 45px;
  height: 45px;
  border-radius: 50%;
  transition: all 0.3s;
}

.day-num {
  font-size: 18px;
  font-weight: 500;
  color: #303133;
}

.lunar-text {
  font-size: 10px;
  color: #909399;
  margin-top: -2px;
}

/* 选中/今天样式 */
.today-circle {
  background-color: #f56c6c; /* 红色背景 - 今天 */
  color: white;
  box-shadow: 0 4px 10px rgba(245, 108, 108, 0.4);
}

.selected-circle {
  background-color: #e6a23c; /* 黄色背景 - 选中 */
  color: white;
  box-shadow: 0 4px 10px rgba(230, 162, 60, 0.4);
}

.today-circle .day-num,
.today-circle .lunar-text,
.selected-circle .day-num,
.selected-circle .lunar-text {
  color: white;
}

.day-cell.other-month .day-num,
.day-cell.other-month .lunar-text {
  color: #c0c4cc;
}

/* 状态徽标 */
.status-badge {
  position: absolute;
  top: 0;
  right: 5px;
  font-size: 10px;
  padding: 1px 2px;
  border-radius: 2px;
  transform: scale(0.8);
}

.status-badge.rest {
  color: #f56c6c;
}

.status-badge.work {
  color: #606266;
}

/* 事件点 */
.event-dot-styled {
  position: absolute;
  bottom: 2px;
  width: 4px;
  height: 4px;
  background-color: #409EFF;
  border-radius: 50%;
}

/* 事件列表样式 */
.events-card {
  margin-bottom: 20px;
}

.events-list {
  max-height: 200px;
  overflow-y: auto;
}

.event-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}

.event-item:last-child {
  border-bottom: none;
}

.event-content {
  flex: 1;
}

.event-title {
  font-weight: 500;
  color: #32325d;
  margin-bottom: 4px;
}

.event-time {
  font-size: 12px;
  color: #909399;
}

/* 添加事件表单样式 */
.add-event-card {
  margin-bottom: 20px;
}

/* 右键菜单样式 */
.context-menu {
  position: fixed;
  background: white;
  border: 1px solid #ebeef5;
  box-shadow: 0 2px 12px 0 rgba(0,0,0,.1);
  border-radius: 4px;
  padding: 5px 0;
  z-index: 3000;
  min-width: 120px;
}

.menu-item {
  padding: 8px 16px;
  cursor: pointer;
  font-size: 14px;
  color: #606266;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: background-color 0.2s;
}

.menu-item:hover {
  background-color: #ecf5ff;
  color: #409EFF;
}
</style>

<style>
/* 全局样式或针对 append-to-body 的弹窗样式 */
.event-dialog-glass {
  border-radius: 16px !important;
  overflow: hidden;
  box-shadow: 0 15px 35px rgba(50, 50, 93, 0.1), 0 5px 15px rgba(0, 0, 0, 0.07) !important;
  background: rgba(255, 255, 255, 0.95) !important;
  backdrop-filter: blur(10px);
}

.event-dialog-glass .el-dialog__header {
  background: transparent !important;
  padding: 15px 20px 5px !important;
}

.event-dialog-glass .el-dialog__title {
  color: #32325d !important;
  font-weight: 600;
  letter-spacing: 1px;
}

.event-dialog-glass .el-dialog__headerbtn .el-dialog__close {
  color: #909399 !important;
}

.event-dialog-glass .el-dialog__body {
  padding: 10px 25px 25px !important;
}

.event-dialog-glass .el-form-item__label {
  font-weight: 500;
  color: #525f7f;
}

.event-dialog-glass .el-input__inner {
  border-radius: 8px;
  border: 1px solid #e9ecef;
  background-color: #f8f9fa;
  transition: all 0.3s;
}

.event-dialog-glass .el-input__inner:focus {
  border-color: #764ba2;
  background-color: #fff;
  box-shadow: 0 0 0 3px rgba(118, 75, 162, 0.1);
}

.event-dialog-glass .dialog-footer-btn {
  background: linear-gradient(135deg, #89f7fe 0%, #66a6ff 100%);
  border: none;
  border-radius: 25px;
  height: 40px;
  font-weight: 600;
  letter-spacing: 1px;
  box-shadow: 0 4px 6px rgba(50, 50, 93, 0.11), 0 1px 3px rgba(0, 0, 0, 0.08);
  transition: all 0.3s;
  color: white;
}

.event-dialog-glass .dialog-footer-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 7px 14px rgba(50, 50, 93, 0.1), 0 3px 6px rgba(0, 0, 0, 0.08);
  background: linear-gradient(135deg, #66a6ff 0%, #89f7fe 100%);
}

.event-dialog-glass .dialog-footer-btn:active {
  transform: translateY(1px);
}
</style>
