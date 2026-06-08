# 运行环境与依赖清单

本文档记录运行“杏坛新语智课交流厅”项目所需的系统环境、前端依赖、后端依赖、数据库配置和端口要求。

## 1. 基础环境

| 环境 | 要求 |
| --- | --- |
| 操作系统 | Windows、macOS、Linux 均可 |
| JDK | Java 21 |
| Maven | 3.8+ |
| Node.js | 16+ 或 18+ |
| npm | 随 Node.js 安装即可 |
| 数据库 | MySQL 8.x 推荐 |
| 浏览器 | Chrome、Edge、Firefox 等现代浏览器 |

检查命令：

```bash
java -version
mvn -v
node -v
npm -v
mysql --version
```

## 2. 后端运行环境

后端目录：

```bash
springboot/
```

后端框架与版本：

| 依赖 | 版本 |
| --- | --- |
| Spring Boot | 3.5.0 |
| Java | 21 |
| MyBatis Spring Boot Starter | 3.0.3 |
| MySQL Connector/J | 由 Spring Boot 管理 |
| tk.mybatis mapper | 4.1.5 |
| PageHelper | 1.4.7 |
| Java JWT | 3.10.3 |
| Hutool | 5.3.7 |
| Apache POI OOXML | 4.1.2 |
| easy-captcha | 1.6.2 |
| kaptcha | 2.3.2 |
| guava-rate-limiter | 19.0 |

后端 Maven 依赖在 `springboot/pom.xml` 中声明，启动或打包时 Maven 会自动下载。

启动命令：

```bash
cd springboot
mvn spring-boot:run
```

打包命令：

```bash
cd springboot
mvn clean package
```

## 3. 前端运行环境

前端目录：

```bash
vue/
```

前端生产依赖：

| 依赖 | 版本 |
| --- | --- |
| vue | ^2.6.14 |
| vue-router | ^3.5.1 |
| element-ui | ^2.15.13 |
| axios | ^1.4.0 |
| core-js | ^3.8.3 |
| dompurify | ^3.2.2 |
| lunar-javascript | ^1.7.7 |

前端开发依赖：

| 依赖 | 版本 |
| --- | --- |
| @vue/cli-service | ~5.0.0 |
| @vue/cli-plugin-babel | ~5.0.0 |
| @vue/cli-plugin-router | ~5.0.0 |
| vue-template-compiler | ^2.6.14 |

安装与启动：

```bash
cd vue
npm install
npm run serve
```

构建命令：

```bash
cd vue
npm run build
```

## 4. 数据库要求

默认数据库配置位于：

```text
springboot/src/main/resources/application.yml
```

默认连接信息：

```yaml
server:
  port: 8081

spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:}
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:S-Tchat}?useUnicode=true&characterEncoding=utf-8&allowMultiQueries=true&useSSL=false&serverTimezone=GMT%2b8&allowPublicKeyRetrieval=true
```

需要准备的数据库：

```sql
CREATE DATABASE `S-Tchat` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

项目中的 SQL 脚本：

| 文件 | 作用 |
| --- | --- |
| `file/sql/init_base_schema.sql` | 创建原项目基础表：`user`、`notice`、`imsingle`、`imgroup`、`log` |
| `file/sql/migration_add_friend_table.sql` | 新增好友表 |
| `file/sql/migration_add_rooms.sql` | 新增群房间表、房间成员表、群消息 room_id |
| `file/sql/migration_add_room_no.sql` | 新增 9 位群号字段与唯一索引 |
| `file/sql/migration_fill_room_no.sql` | 为已有群房间补齐群号 |
| `file/sql/migration_add_notice_column.sql` | 为群房间新增 notice 字段 |
| `file/sql/migration_rbac_file_system.sql` | 新增 RBAC 角色权限、文件资源、文件访问审计表与默认数据 |
| `file/sql/migration_file_resource_acl.sql` | 单独补齐文件级 ACL 表，适用于已执行过旧版 RBAC 脚本的数据库 |
| `file/sql/migration_file_share_and_recycle.sql` | 新增文件分享链接表；回收站复用文件资源软删除字段 |
| `springboot/sql/log.sql` | 新增操作日志表 |

新环境建议先执行 `file/sql/init_base_schema.sql` 创建基础表，再执行上面的增量脚本。

## 5. 邮件服务要求

注册和找回密码依赖 SMTP 邮件服务。

默认配置位于：

```text
springboot/src/main/resources/application.yml
```

需要配置：

```yaml
spring:
  mail:
    host: smtp.qq.com
    username: 你的QQ邮箱
    password: QQ邮箱SMTP授权码
    port: 587
```

说明：

- QQ 邮箱需要在邮箱设置中开启 SMTP 服务。
- `password` 应填写 SMTP 授权码，不是 QQ 登录密码。
- 部署时建议把邮箱账号和授权码改为私有配置或环境变量管理。

## 6. 端口与网络

| 服务 | 默认地址 |
| --- | --- |
| 前端开发服务 | `http://localhost:8080` |
| 后端 HTTP 服务 | `http://localhost:8081` |
| MySQL | `localhost:3306` |
| 单聊 WebSocket | `ws://localhost:8081/imserverSingle` |
| 群聊 WebSocket | `ws://localhost:8081/imserver/{username}/{avatar}?token=...` |
| QQ 邮箱 SMTP | `smtp.qq.com:587` |

前端 `vue/vue.config.js` 已将 `/api` 代理到 `http://localhost:8081`。

注意：部分请求、上传地址和 WebSocket 地址在前端源码中硬编码为 `localhost:8081`。如果后端地址改变，需要同步修改：

- `vue/src/utils/request.js`
- `vue/src/views/Layout.vue`
- `vue/src/views/FileManager.vue`
- `vue/src/views/ShareDownload.vue`
- `vue/src/views/ImSingle.vue`
- `vue/src/views/ImGoup.vue`
- `vue/src/views/Person.vue`

## 7. 文件上传环境

后端文件上传目录：

```text
~/springboot_files/
```

要求：

- 当前运行后端的系统用户需要有该目录的读写权限。
- 单个上传文件最大 100MB。
- 单次请求最大 100MB。
- 默认头像使用 `/files/qy-default.png`，首次运行时需要确保上传目录中存在对应文件，或修改后端默认头像地址。

## 8. 运行顺序

推荐启动顺序：

1. 启动 MySQL。
2. 创建 `S-Tchat` 数据库。
3. 执行 `file/sql/init_base_schema.sql` 创建原项目基础表。
4. 导入好友、群房间、日志等增量 SQL。
5. 执行 `file/sql/migration_rbac_file_system.sql` 初始化不少于 6 个 RBAC 角色和文件权限。
6. 如果数据库之前已经执行过旧版 RBAC 脚本，再执行 `file/sql/migration_file_resource_acl.sql` 补齐文件级 ACL 表。
7. 执行 `file/sql/migration_file_share_and_recycle.sql` 创建文件分享链接表。
8. 检查 `application.yml` 中数据库和邮件配置。
9. 启动后端。
10. 启动前端。
11. 浏览器访问 `http://localhost:8080`。

## 9. 快速启动命令

后端：

```bash
cd springboot
mvn spring-boot:run
```

前端：

```bash
cd vue
npm install
npm run serve
```

访问：

```text
http://localhost:8080
```

后端健康检查：

```text
http://localhost:8081/ping
```
