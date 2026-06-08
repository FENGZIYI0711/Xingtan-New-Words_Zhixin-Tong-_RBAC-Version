# 📣 杏坛新语智信通

这是一个面向师生交流场景的前后端分离聊天室系统。前端使用Vue 2+Element UI，后端使用Spring Boot + MyBatis + MySQL，并通过 WebSocket支持单聊、群聊、系统通知和实时未读提醒。

## 📚 主要功能

- 用户登录、邮箱验证码注册、邮箱找回密码、图形验证码校验
- 个人资料维护、头像上传、密码修改
- 好友申请、好友审批、好友列表、删除好友
- 单人聊天：文本、表情、图片、文件、未读统计、撤回、删除、聊天背景
- 群组聊天：创建房间、9 位群号、私有房间邀请码、申请入群、审批入群、邀请好友、踢出成员、离开/删除房间、群消息未读统计
- 系统首页：公告列表、公告未读状态、农历日历、本地日程
- 管理端：用户管理、系统公告管理、操作日志管理
- RBAC 文件访问控制：不少于 6 个角色、角色权限分配、权限矩阵、安全管理仪表盘、文件级 ACL、资源管理器式文件访问、文件分享链接、回收站、文件访问审计
- 后端能力：JWT、AOP 操作日志、全局限流、跨域配置、文件上传、WebSocket 推送

## 🪢 技术栈

前端：

- Vue 2.6
- Vue Router 3
- Element UI 2
- Axios
- DOMPurify
- lunar-javascript

后端：

- Java 21
- Spring Boot 3.5
- MyBatis / tk.mybatis
- MySQL
- PageHelper
- Java JWT
- Hutool
- WebSocket
- QQ 邮箱 SMTP
- Kaptcha 图形验证码

## 📚 目录结构

```text
.
├── vue/                         # 前端 Vue 项目
│   ├── src/
│   │   ├── views/               # 页面：登录、首页、单聊、群聊、管理页等
│   │   ├── router/              # 路由和登录守卫
│   │   ├── utils/request.js     # Axios 封装
│   │   └── assets/              # 图片、样式、字体、表情配置
│   └── vue.config.js            # 前端开发端口和 /api 代理
├── springboot/                  # 后端 Spring Boot 项目
│   ├── src/main/java/com/example/
│   │   ├── controller/          # REST 接口
│   │   ├── service/             # 业务逻辑
│   │   ├── dao/                 # MyBatis Mapper 接口
│   │   ├── entity/              # 实体类
│   │   ├── common/              # JWT、WebSocket、限流、日志、跨域等公共配置
│   │   └── utils/               # 邮件工具
│   ├── src/main/resources/
│   │   ├── application.yml      # 服务端口、数据库、邮件、MyBatis 配置
│   │   └── mapper/              # MyBatis XML
│   └── sql/                     # 部分数据库脚本
└── file/sql/                    # 好友、群房间相关迁移脚本
```

## 🖥️ 本地运行

### 1. 准备环境

- JDK 21
- Maven 3.8+
- Node.js 16+ 或 18+
- MySQL 8.x

### 2. 初始化数据库

后端默认连接：

```yaml
数据库名: S-Tchat
地址: localhost:3306
用户: root
密码: 默认空密码；如本机 MySQL 设置了密码，请通过 `DB_PASSWORD` 环境变量传入
```

如需修改，可以编辑 `springboot/src/main/resources/application.yml`，也可以在启动后端时设置 `DB_USERNAME`、`DB_PASSWORD`、`DB_HOST`、`DB_PORT`、`DB_NAME` 环境变量。

项目中包含的数据库 SQL：

- `file/sql/init_base_schema.sql`：创建原项目基础表 `user`、`notice`、`imsingle`、`imgroup`、`log`
- `file/sql/migration_add_friend_table.sql`
- `file/sql/migration_add_rooms.sql`
- `file/sql/migration_add_room_no.sql`
- `file/sql/migration_fill_room_no.sql`
- `file/sql/migration_add_notice_column.sql`
- `file/sql/migration_rbac_file_system.sql`
- `file/sql/migration_file_resource_acl.sql`：已执行过旧版 RBAC 脚本的数据库，可单独执行该脚本补齐文件级权限表
- `file/sql/migration_file_share_and_recycle.sql`：新增文件分享链接表；回收站复用文件资源软删除字段
- `springboot/sql/log.sql`
- `mysql -uroot -p S-Tchat < docker/mysql-init/sql/11_seed_admin_bcrypt.sql`

新环境建议先执行 `file/sql/init_base_schema.sql`，再执行其他增量脚本。


### 补充：
```bash
export MAIL_USERNAME=2089761051@qq.com
export MAIL_PASSWORD=你的QQ邮箱授权码
export JWT_SECRET=至少32位的随机字符串
export JWT_SECRET=dev-secret-dev-secret-dev-secret-32

export MAIL_USERNAME=你的QQ邮箱
export MAIL_PASSWORD=你的QQ邮箱SMTP授权码
export JWT_SECRET=至少32位的随机字符串
```

### 3. 启动后端

```bash
cd springboot
mvn spring-boot:run
```

后端默认端口：`http://localhost:8081`

健康检查：

```text
GET http://localhost:8081/ping
```

### 4. 启动前端

```bash
cd vue
npm install
npm run serve
```

前端默认端口：`http://localhost:8080`

`vue/vue.config.js` 已把 `/api` 代理到后端 `8081`，登录页验证码使用 `/api/captcha`。多数业务请求和 WebSocket 地址目前硬编码为 `localhost:8081`。

## 📦 关键接口

REST 接口：

- `POST /user/login` 登录
- `POST /user/emailRegister` 邮箱验证码注册
- `POST /user/resetPassword` 找回密码
- `GET /captcha` 图形验证码
- `POST /files/upload` 文件上传
- `GET /files/{flag}` 文件访问
- `GET /friend` 好友列表
- `POST /friend/add` 发起好友申请
- `POST /friend/approve` 同意好友申请
- `GET /imsingle` 单聊记录
- `GET /imsingle/unReadNums` 单聊未读数
- `POST /imsingle/recall/{id}` 撤回单聊消息
- `GET /imGroup/room/{roomId}` 群聊消息
- `GET /imGroup/unreadCounts/{userId}` 群聊房间未读数
- `POST /imRoom` 创建群聊房间
- `GET /imRoom/my` 我的房间
- `POST /imRoom/{id}/applyJoin` 申请入群
- `POST /imRoom/{id}/approveJoin` 同意入群
- `POST /imRoom/{id}/invite` 邀请好友入群
- `GET /notice` 公告列表
- `GET /log/search` 操作日志分页查询
- `GET /rbac/me` 当前用户角色权限
- `GET /securityDashboard/overview` 安全管理仪表盘统计数据
- `GET /rbac/roles` 角色列表
- `POST /rbac/roles` 新增/更新角色
- `PUT /rbac/roles/{id}/permissions` 为角色分配权限
- `PUT /rbac/users/{userId}/roles` 为用户分配角色
- `GET /fileResource/children` 文件资源列表
- `POST /fileResource/folder` 新建文件夹
- `POST /fileResource/upload` 上传受控文件
- `PUT /fileResource/{id}` 更新文件/文件夹信息
- `DELETE /fileResource/{id}` 删除文件/文件夹
- `GET /fileResource/trash` 查看资源回收站
- `POST /fileResource/trash/{id}/restore` 从回收站恢复资源
- `DELETE /fileResource/trash/{id}/purge` 彻底删除回收站资源
- `GET /fileResource/{id}/download` 下载文件
- `GET /fileResource/{id}/preview` 预览文件
- `GET /fileResource/{id}/acl` 查看文件/文件夹级角色权限
- `PUT /fileResource/{id}/acl` 保存文件/文件夹级角色权限
- `POST /fileResource/{id}/share` 创建文件分享链接
- `GET /fileResource/{id}/shares` 查看文件分享链接
- `DELETE /fileResource/share/{shareId}` 停用文件分享链接
- `GET /share/{token}/info` 查看分享链接信息
- `GET /share/{token}/download` 通过分享链接下载文件
- `GET /fileResource/audit` 文件访问审计日志

WebSocket：

- `ws://localhost:8081/imserverSingle` 单聊消息通道
- `ws://localhost:8081/imserver/{username}/{avatar}?token=...` 群聊/在线用户通道

## 💖 配置说明

- 文件上传目录是用户主目录下的 `~/springboot_files/`。
- 默认头像地址是 `http://localhost:8081/files/qy-default.png`，如首次运行头像无法显示，请把默认头像文件放入上传目录，或修改 `UserService` 中的默认头像地址。
- 邮件验证码依赖 `spring.mail.*` 配置。真实部署时建议把邮箱授权码改为环境变量或本地私有配置，不要提交到仓库。
- JWT 过期时间当前为 2 小时，签名密钥使用用户密码哈希。
- `RateLimiterInterceptor` 对所有接口做 50 QPS 级别的全局限流。

## ‼️ 开发提示

- 后端统一返回结构为 `Result`：成功 `code = "0"`，失败 `code = "-1"`。
- 前端登录后把用户信息和 token 存入 `localStorage.user`，请求拦截器会自动把 token 放入请求头。
- 管理菜单只在 `user.role === "ADMIN"` 时显示。
- 单聊通知类型包括 `apply_friend`、`agree_friend`、`apply_join`、`agree_join`。
- 群聊房间成员关系由 `im_room_user` 持久化，WebSocket 加入房间时后端会再次校验成员身份。
- 日历事件当前存于前端内存，刷新页面后不会保留。
- RBAC 文件模块通过 `@RequirePermission` 注解在后端做强制权限校验；前端隐藏按钮只是交互优化。
- 文件级 ACL 存储在 `file_resource_permission` 表；文件/文件夹未配置 ACL 时使用全局角色权限，配置后子资源会继承最近一级 ACL。
- 文件分享链接存储在 `file_share_link` 表，支持过期时间、提取码、最大下载次数和匿名访问开关。
- 回收站基于 `file_resource.deleted` 实现，普通删除只进入回收站，彻底删除会清理文件记录、文件级 ACL、分享链接和磁盘文件。
- 新增的默认 RBAC 角色包括 `SUPER_ADMIN`、`SECURITY_ADMIN`、`FILE_ADMIN`、`TEACHER`、`ASSISTANT`、`STUDENT`、`GUEST`。

## 🙌 常见问题

1. 验证码加载失败  
   请确认前端通过 `npm run serve` 启动，并且后端 `8081` 正常运行，因为验证码地址走的是前端代理 `/api/captcha`。

2. 聊天或上传失败  
   检查 `vue/src/utils/request.js`、聊天页 WebSocket 地址和上传地址中的 `localhost:8081` 是否符合当前后端地址。

3. 新环境没有表  
   先导入基础业务表，再执行 `file/sql/` 和 `springboot/sql/` 下的增量脚本。

4. 邮件验证码发送失败  
   检查 QQ 邮箱 SMTP 是否开启，以及 `spring.mail.username` 和授权码是否正确。



## ⚙️ 数据库管理员密码更新

由于后端密码加密方式已经从 MD5 改为 BCrypt，数据库中原有的 MD5 密码无法继续用于登录。
如果需要初始化或修复管理员账号，可以执行以下 SQL：

```sql
UPDATE `user`
SET `password` = '$2a$12$Kh8OFj8Qqy9cuw0Fp7sQ3.9GrcbDTRPwykfhSx1vyqL8Qxf1bLmxW',
    role = 'ADMIN'
WHERE `student_id` = 'admin001';
```


### PS：管理员账号
```
管理员账号和密码：
学号/工号：admin001
密码：Admin@123456
https://sensuous-unmatched-flypaper.ngrok-free.dev/login
```
