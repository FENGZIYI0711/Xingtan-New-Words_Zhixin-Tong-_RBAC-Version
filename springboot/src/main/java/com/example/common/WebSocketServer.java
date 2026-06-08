package com.example.common;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.URLUtil;
import cn.hutool.json.JSONUtil;
import com.example.entity.ImGroup;
import com.example.service.ImGroupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * websocket服务
 */
@ServerEndpoint(value = "/imserver/{username}/{avatar}")
@Component
public class WebSocketServer implements InitializingBean {
    private static final Logger log = LoggerFactory.getLogger(WebSocketServer.class);
    /**
     * 记录当前在线连接数
     */
    public static final Map<String, Session> sessionMap = new ConcurrentHashMap<>();
    public static final Map<String, Object> userMap = new ConcurrentHashMap<>();
    /** roomId -> sessions in room */
    public static final Map<Integer, Set<Session>> roomSessions = new ConcurrentHashMap<>();
    /** sessionId -> roomIds the session has joined */
    public static final Map<String, Set<Integer>> sessionRooms = new ConcurrentHashMap<>();

    @Resource
    ImGroupService imGroupService;
    @Resource
    com.example.dao.UserDao userDao;
    @Resource
    com.example.service.ImRoomUserService imRoomUserService;

    static ImGroupService staticImGroupService;
    static com.example.dao.UserDao staticUserDao;
    static com.example.service.ImRoomUserService staticImRoomUserService;

    /**
     * 连接建立成功调用的方法
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("username") String username, @PathParam("avatar") String avatar) {
        sessionMap.put(session.getId(), session);
        // 尝试从 query string 中读取 token，以便解析 userId
        String query = session.getQueryString();
        Integer uid = null;
        if (query != null && query.contains("token=")) {
            try {
                String token = null;
                for (String part : query.split("&")) {
                    if (part.startsWith("token=")) {
                        token = part.substring("token=".length());
                        break;
                    }
                }
                if (token != null) {
                    // 前端可能进行了 encodeURIComponent，这里需要解码
                    token = URLUtil.decode(token);
                    uid = com.example.common.JwtTokenUtils.getUserIdFromToken(token);
                }
            } catch (Exception e) {
                log.warn("解析 websocket query token 失败", e);
            }
        }
        Dict user = Dict.create().set("name", URLUtil.decode(Base64.decodeStr(username))).set("avatar", URLUtil.decode(Base64.decodeStr(avatar)));
        if (uid != null) {
            try {
                com.example.entity.User u = staticUserDao.selectByPrimaryKey(uid);
                if (u != null) {
                    user.set("id", u.getId());
                    user.set("name", u.getName());
                    user.set("avatar", u.getAvatar());
                }
            } catch (Exception e) {
                log.warn("通过 userId 查询用户失败", e);
            }
        }
        userMap.put(session.getId(), user);
        log.info("userMap: {}", userMap);
        log.info("[onOpen] 有新用户加入，session={}, 当前在线人数为：{}", session.getId(), sessionMap.size());
        sendAllMessage(JSONUtil.toJsonStr(Dict.create().set("users", userMap.values())));  // 后台发送消息给所有的客户端
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose(Session session) {
        sessionMap.remove(session.getId());
        userMap.remove(session.getId());
        // 从所有房间移除
        Set<Integer> rooms = sessionRooms.remove(session.getId());
        if (rooms != null) {
            for (Integer roomId : rooms) {
                Set<Session> set = roomSessions.get(roomId);
                if (set != null) {
                    set.remove(session);
                    if (set.isEmpty()) roomSessions.remove(roomId);
                }
            }
        }
        log.info("[onClose] 有一连接关闭，session={}, 当前在线人数为：{}", session.getId(), sessionMap.size());
        sendAllMessage(JSONUtil.toJsonStr(Dict.create().set("users", userMap.values())));  // 后台发送消息给所有的客户端
    }

    /**
     * 收到客户端消息后调用的方法
     * 后台收到客户端发送过来的消息
     * onMessage 是一个消息的中转站
     * 接受 浏览器端 socket.send 发送过来的 json数据
     * @param message 客户端发送过来的消息
     */
    @OnMessage
    public void onMessage(String message, Session fromSession) {
        log.info("服务端收到消息:{}", message);
        ImGroup imGroup = JSONUtil.toBean(message, ImGroup.class);
        String t = imGroup.getType();
        // join/leave 控制消息，不存库，仅更新内存映射
        if ("join".equals(t)) {
            Integer roomId = imGroup.getRoomId();
            if (roomId != null) {
                // 验证：只有已在 im_room_user 中的用户可以通过 websocket 加入房间
                Object userObj = userMap.get(fromSession.getId());
                String name = null;
                if (userObj instanceof Dict) {
                    name = ((Dict) userObj).getStr("name");
                }
                if (name == null) return;
                // 根据用户名查找用户id
                try {
                    com.example.entity.User u = staticUserDao.findByName(name);
                    if (u == null) return;
                    if (!staticImRoomUserService.isMember(roomId, u.getId())) {
                        // 未加入，不允许 websocket 加入
                        fromSession.getBasicRemote().sendText(JSONUtil.toJsonStr(Dict.create().set("error", "not_member").set("roomId", roomId)));
                        return;
                    }
                    joinRoom(fromSession, roomId);
                    // 只广播该房间内的用户列表
                    Set<Session> members = roomSessions.get(roomId);
                    Object usersForRoom = members == null ? null : members.stream().map(s -> userMap.get(s.getId())).toList();
                    sendToRoom(JSONUtil.toJsonStr(Dict.create().set("roomId", roomId).set("users", usersForRoom)), roomId);
                } catch (Exception ex) {
                    log.error("websocket join 验证失败", ex);
                }
            }
            return;
        }
        if ("leave".equals(t)) {
            Integer roomId = imGroup.getRoomId();
            if (roomId != null) {
                leaveRoom(fromSession, roomId);
                // 不在 websocket 层删除持久化记录；持久化删除由 HTTP /imRoom/{id}/leave 处理
                Set<Session> members2 = roomSessions.get(roomId);
                Object usersForRoom2 = members2 == null ? null : members2.stream().map(s -> userMap.get(s.getId())).toList();
                sendToRoom(JSONUtil.toJsonStr(Dict.create().set("roomId", roomId).set("users", usersForRoom2)), roomId);
            }
            return;
        }
        imGroup.setTime(DateUtil.now());
        // 验证：如果带 roomId，则必须是该房间的成员才能发送消息；同时以服务器端的用户信息覆盖客户端传入的 name/avatar，避免伪造
        Integer roomId = imGroup.getRoomId();
        // 获取当前会话对应的用户（由 onOpen 设置）
        Object userObj = userMap.get(fromSession.getId());
        Integer uid = null;
        if (userObj instanceof Dict) {
            uid = ((Dict) userObj).getInt("id");
        }
        // 如果能确定当前用户，则将消息的姓名/头像替换为服务器端可信信息
        if (uid != null) {
            try {
                com.example.entity.User curUser = staticUserDao.selectByPrimaryKey(uid);
                if (curUser != null) {
                    imGroup.setName(curUser.getName());
                    imGroup.setAvatar(curUser.getAvatar());
                }
            } catch (Exception e) {
                log.warn("尝试从 userId 获取用户信息失败", e);
            }
        }
        // 如果是房间消息，校验是否为成员
        if (roomId != null) {
            Integer checkUid = null;
            if (uid != null) {
                checkUid = uid;
            } else {
                // fallback: try to find by name in case token not set
                String name = imGroup.getName();
                try {
                    com.example.entity.User u = staticUserDao.findByName(name);
                    if (u != null) checkUid = u.getId();
                } catch (Exception ex) {
                    log.warn("通过名字查询用户失败", ex);
                }
            }
            if (checkUid == null || !staticImRoomUserService.isMember(roomId, checkUid)) {
                log.warn("WebSocket message rejected: not a member. roomId={}, userId={}, name={}", roomId, checkUid, imGroup.getName());
                // 如果未加入房间，反馈错误并拒绝存储
                try {
                    fromSession.getBasicRemote().sendText(JSONUtil.toJsonStr(Dict.create().set("error", "not_member").set("roomId", roomId)));
                } catch (IOException io) {
                    log.warn("发送 not_member 错误消息失败", io);
                }
                return; // 拒绝处理该消息
            }
        }
        // 检查并防止 XSS：简单替换 < 和 >，更建议使用成熟的 HTML sanitizer
        // try {
        //     String content = imGroup.getContent();
        //     if (content != null) {
        //         content = content.replaceAll("<", "&lt;").replaceAll(">", "&gt;");
        //         imGroup.setContent(content);
        //     }
        // } catch (Exception e) {
        //     log.warn("sanitize content failed", e);
        // }
        // 存储数据到数据库
        staticImGroupService.add(imGroup);
        String jsonStr = JSONUtil.toJsonStr(imGroup);  // 处理后的消息体
        if (roomId != null) {
            this.sendToRoom(jsonStr, roomId);
            log.info("[onMessage] 发送房间消息 roomId={}：{}", roomId, jsonStr);
        } else {
            // 如果没有 roomId 则按全局广播（保持兼容）
            this.sendAllMessage(jsonStr);
            log.info("[onMessage] 发送全局消息：{}", jsonStr);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.error("[onError] 发生错误", error);
    }

    /**
     * 服务端发送消息给除了自己的其他客户端
     */
    private void sendMessage(Session fromSession, String message) {
        sessionMap.values().forEach(session -> {
            if (fromSession != session) {
                log.info("服务端给客户端[{}]发送消息{}", session.getId(), message);
                try {
                    session.getBasicRemote().sendText(message);
                } catch (IOException e) {
                    log.error("服务端发送消息给客户端异常", e);
                }
            }
        });
    }

    /**
     * 服务端发送消息给所有客户端
     */
    private void sendAllMessage(String message) {
        try {
            for (Session session : sessionMap.values()) {
                log.info("服务端给客户端[{}]发送消息{}", session.getId(), message);
                session.getBasicRemote().sendText(message);
            }
        } catch (Exception e) {
            log.error("服务端发送消息给客户端失败", e);
        }
    }

    /** 向指定房间内的所有会话发送消息 */
    private void sendToRoom(String message, Integer roomId) {
        try {
            Set<Session> set = roomSessions.get(roomId);
            if (set == null) return;
            for (Session session : set) {
                log.info("服务端给房间[{}]客户端[{}]发送消息{}", roomId, session.getId(), message);
                session.getBasicRemote().sendText(message);
            }
        } catch (Exception e) {
            log.error("服务端发送房间消息失败", e);
        }
    }

    private void joinRoom(Session session, Integer roomId) {
        roomSessions.computeIfAbsent(roomId, k -> ConcurrentHashMap.newKeySet()).add(session);
        sessionRooms.computeIfAbsent(session.getId(), k -> ConcurrentHashMap.newKeySet()).add(roomId);
    }

    private void leaveRoom(Session session, Integer roomId) {
        Set<Session> set = roomSessions.get(roomId);
        if (set != null) {
            set.remove(session);
            if (set.isEmpty()) roomSessions.remove(roomId);
        }
        Set<Integer> rooms = sessionRooms.get(session.getId());
        if (rooms != null) {
            rooms.remove(roomId);
            if (rooms.isEmpty()) sessionRooms.remove(session.getId());
        }
    }

    @Override
    public void afterPropertiesSet() {
        staticImGroupService = imGroupService;
        staticUserDao = userDao;
        staticImRoomUserService = imRoomUserService;
    }

    public static void sendInfo(String message) {
        for (Session session : sessionMap.values()) {
            try {
                session.getBasicRemote().sendText(message);
            } catch (IOException e) {
                log.error("发送消息失败", e);
            }
        }
    }
}
