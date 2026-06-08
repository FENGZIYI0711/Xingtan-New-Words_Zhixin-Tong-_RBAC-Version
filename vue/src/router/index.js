import Vue from 'vue'
import VueRouter from 'vue-router'
import Home from '@/views/Home.vue'
import Login from "@/views/Login.vue";
import User from "@/views/User.vue";
import Layout from "@/views/Layout.vue";
import Register from "@/views/Register";
import ImSingle from "@/views/ImSingle";
import ImGroup from "@/views/ImGoup";
import Person from "@/views/Person";
import Notice from "@/views/Notice";
import SystemNotice from "@/views/SystemNotice";
import Password from "@/views/Password";
import Forgot from "@/views/Forgot";
import Log from "@/views/Log";
import FileManager from "@/views/FileManager";
import RoleManage from "@/views/RoleManage";
import FileAudit from "@/views/FileAudit";
import PermissionMatrix from "@/views/PermissionMatrix";
import RecycleBin from "@/views/RecycleBin";
import ShareDownload from "@/views/ShareDownload";
import SecurityDashboard from "@/views/SecurityDashboard";

Vue.use(VueRouter)

const routes = [
  { path: '/login', component: Login },
  { path: '/register', component: Register },
  { path: '/forgot', component: Forgot },
  { path: '/share/:token', component: ShareDownload },
  { path: '/', component: Layout,
    children: [
      { path: '', component: Home },
      { path: 'user', component: User },
      { path: 'notice', component: Notice },
      { path: 'systemNotice', component: SystemNotice },
      { path: 'imSingle', component: ImSingle },
      { path: 'imGroup', component: ImGroup },
      { path: 'person', component: Person },
      { path: 'password', component: Password },
      { path: 'log', component: Log },
      { path: 'fileManager', component: FileManager },
      { path: 'securityDashboard', component: SecurityDashboard },
      { path: 'roleManage', component: RoleManage },
      { path: 'permissionMatrix', component: PermissionMatrix },
      { path: 'fileAudit', component: FileAudit },
      { path: 'recycleBin', component: RecycleBin },
    ]
  },
]

const router = new VueRouter({
  mode: 'history',
  base: process.env.BASE_URL,
  routes
})

const originalPush = VueRouter.prototype.push
VueRouter.prototype.push = function push(location) {
  return originalPush.call(this, location).catch(err => err)
}

// 路由守卫
router.beforeEach((to ,from, next) => {
  const user = localStorage.getItem("user");
  if (!user && to.path !== '/login' && to.path !== '/register' && to.path !== '/forgot' && !to.path.startsWith('/share/')) {
    return next("/login");
  }
  next();
})

export default router
