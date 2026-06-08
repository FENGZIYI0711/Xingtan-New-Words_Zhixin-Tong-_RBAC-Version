package com.example.controller;

import com.example.common.Result;
import com.example.common.JwtTokenUtils;
import com.example.entity.ImRoom;
import com.example.entity.User;
import com.example.service.ImRoomService;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import jakarta.websocket.Session;
import java.util.Set;
import cn.hutool.core.lang.Dict;
import cn.hutool.json.JSONUtil;
import com.example.entity.ImSingle;
import cn.hutool.core.date.DateUtil;

@RestController
@RequestMapping(value = "/imRoom")
public class ImRoomController {

    private static final Logger log = LoggerFactory.getLogger(ImRoomController.class);

    @Resource
    private ImRoomService imRoomService;
    @Resource
    private com.example.service.ImRoomUserService imRoomUserService;
    @Resource
    private com.example.dao.UserDao userDao;
    @Resource
    private com.example.service.ImSingleService imSingleService;
    

    @PostMapping
    @Transactional
    public Result create(@RequestBody ImRoom room) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        room.setOwnerId(user.getId());
        if (room.getIsPrivate() != null && room.getIsPrivate()) {
            if (room.getInviteCode() == null || room.getInviteCode().trim().isEmpty()) {
                return Result.error("私有群需要inviteCode");
            }
        }
        // generate a random 9-digit room number and ensure uniqueness
        int attempt = 0;
        final int maxAttempts = 10;
        java.util.Random r = new java.util.Random();
        while (attempt < maxAttempts) {
            int roomNo = 100000000 + r.nextInt(900000000); // 9 digits
            // check uniqueness
            try {
                ImRoom foundByNo = imRoomService.findByRoomNo(roomNo);
                if (foundByNo == null) {
                    room.setRoomNo(roomNo);
                    break;
                }
            } catch (Exception e) {
                // in case of DB errors, just break and let create continue
                room.setRoomNo(roomNo);
                break;
            }
            attempt++;
        }
        // If not set (unlikely), generate a final fallback
        if (room.getRoomNo() == null) {
            room.setRoomNo(100000000 + new java.util.Random().nextInt(900000000));
        }
        // try to create and handle potential unique index collisions on room_no
        int createAttempts = 0;
        boolean created = false;
        while (createAttempts < maxAttempts && !created) {
            try {
                imRoomService.create(room);
                created = true;
            } catch (org.springframework.dao.DataIntegrityViolationException e) {
                // likely a duplicate key on room_no; try to regenerate and retry
                log.warn("Room create failed due to integrity violation, retrying: {}", e.getMessage());
                // regenerate a new room number
                int roomNo = 100000000 + r.nextInt(900000000);
                room.setRoomNo(roomNo);
                createAttempts++;
                if (createAttempts >= maxAttempts) {
                    throw new com.example.exception.CustomException("创建房间失败：重复的房间号，请重试");
                }
            }
        }
        log.info("New room created by user={} name={} id={} roomNo={}", user.getName(), room.getName(), room.getId(), room.getRoomNo());
        // 有时 insertSelective 未设置回写 id，尝试通过 owner+name 查找
        if (room.getId() == null) {
            try {
                ImRoom found = imRoomService.findByOwnerAndName(user.getId(), room.getName());
                if (found != null) {
                    room.setId(found.getId());
                }
            } catch (Exception e) {
                log.warn("findByOwnerAndName failed", e);
            }
        }
        Integer roomId = room.getId();
        if (roomId == null) {
            log.error("imRoom create succeeded but roomId=null user={} name={}", user.getId(), room.getName());
            // throw a CustomException so that GlobalExceptionHandler returns the original message
            throw new com.example.exception.CustomException("创建房间失败，未能获取 roomId");
        }
        // 创建房间时自动将创建者加入房间成员表，若失败事务回滚
        com.example.entity.ImRoomUser ru;
        try {
            ru = imRoomUserService.addMember(roomId, user.getId());
        } catch (Exception e) {
            log.error("imRoom create: failed to add owner to member list: user={} room={} error={}", user.getId(), roomId, e.getMessage());
            // wrap into CustomException so error message is returned to client and transaction rolls back
            throw new com.example.exception.CustomException("创建房间失败：加入房间成员失败 - " + (e.getMessage() != null ? e.getMessage() : "未知错误"));
        }
        try {
            boolean imember = imRoomUserService.isMember(roomId, user.getId());
            log.info("imRoom create: post-add membership check: roomId={} userId={} isMember={}", roomId, user.getId(), imember);
        } catch (Exception e) {
            log.warn("imRoom create: check membership failed for roomId={} userId={}", roomId, user.getId());
        }
        log.info("Created room {} and added owner as member id={}, memberId={}", roomId, user.getId(), (ru != null ? ru.getId() : null));
        return Result.success(room);
    }

    @GetMapping
    public Result list() {
        return Result.success(imRoomService.findAll());
    }

    @GetMapping("/{id}")
    public Result detail(@PathVariable Integer id) {
        ImRoom room = imRoomService.findById(id);
        return Result.success(room);
    }

    @PostMapping("/{id}/join")
    public Result join(@PathVariable Integer id, @RequestBody(required = false) ImRoom req) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        if (Boolean.TRUE.equals(room.getIsPrivate())) {
            String code = req == null ? null : req.getInviteCode();
            if (code == null || !code.equals(room.getInviteCode())) {
                return Result.error("私有房间需要正确的 inviteCode");
            }
        }
        // persist membership
        if (!imRoomUserService.isMember(id, user.getId())) {
            try {
                imRoomUserService.addMember(id, user.getId());
            } catch (Exception e) {
                log.error("join: failed to add member user={} roomId={}", user.getId(), id, e);
                return Result.error("加入房间失败: " + e.getMessage());
            }
        }
        return Result.success("joined");
    }

    @PostMapping("/{id}/leave")
    public Result leave(@PathVariable Integer id) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        imRoomUserService.removeMember(id, user.getId());
        return Result.success("left");
    }

    @PostMapping("/{id}/kick")
    public Result kick(@PathVariable Integer id, @RequestBody Integer targetUserId) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        if (!room.getOwnerId().equals(user.getId())) {
            return Result.error("只有房主可踢人");
        }
        imRoomUserService.removeMember(id, targetUserId);
        // 如果该用户当前有 websocket 会话，尝试在内存中把其从房间移除并通知
        try {
            Set<Session> sessions = com.example.common.WebSocketServer.roomSessions.get(id);
            if (sessions != null) {
                for (Session s : sessions) {
                    Object obj = com.example.common.WebSocketServer.userMap.get(s.getId());
                    if (obj instanceof cn.hutool.core.lang.Dict) {
                        cn.hutool.core.lang.Dict d = (cn.hutool.core.lang.Dict) obj;
                        Integer uid = d.getInt("id");
                        if (uid != null && uid.equals(targetUserId)) {
                            // 发送被踢通知，并从房间会话集合移除
                            try {
                                s.getBasicRemote().sendText(JSONUtil.toJsonStr(Dict.create().set("type", "kicked").set("roomId", id)));
                            } catch (Exception e) {
                                // ignore send error
                            }
                            // 从内存映射移除
                            com.example.common.WebSocketServer.roomSessions.get(id).remove(s);
                            java.util.Set<Integer> rs = com.example.common.WebSocketServer.sessionRooms.get(s.getId());
                            if (rs != null) {
                                rs.remove(id);
                                if (rs.isEmpty()) com.example.common.WebSocketServer.sessionRooms.remove(s.getId());
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            // log and continue
        }
        return Result.success("kicked");
    }

    @PostMapping("/{id}/invite")
    public Result invite(@PathVariable Integer id, @RequestBody java.util.Map<String, Integer> params) {
        Integer targetUserId = params.get("targetUserId");
        User inviter = JwtTokenUtils.getCurrentUser();
        if (inviter == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        // 只有房间成员可以邀请
        if (!imRoomUserService.isMember(id, inviter.getId())) return Result.error("只有房间成员可邀请");

        User targetUser = userDao.selectByPrimaryKey(targetUserId);
        if (targetUser != null) {
            // 发送单聊邀请消息
            ImSingle msg = new ImSingle();
            msg.setFromuser(inviter.getRole() + "_" + inviter.getName());
            msg.setFromavatar(inviter.getAvatar());
            msg.setTouser(targetUser.getRole() + "_" + targetUser.getName());
            msg.setToavatar(targetUser.getAvatar());
            msg.setContent(JSONUtil.toJsonStr(Dict.create().set("roomId", room.getId()).set("roomName", room.getName()).set("roomNo", room.getRoomNo())));
            msg.setType("invite");
            msg.setTime(DateUtil.now());
            msg.setReaded(0);
            imSingleService.add(msg);
            log.info("Invited: from={} to={} roomId={}", msg.getFromuser(), msg.getTouser(), room.getId());

            // 通过单聊 WebSocket 推送
            try {
                String jsonStr = JSONUtil.toJsonStr(msg);
                for (java.util.Map.Entry<String, jakarta.websocket.Session> entry : com.example.common.WebSocketSingleServer.sessionMap.entrySet()) {
                    try {
                        entry.getValue().getBasicRemote().sendText(jsonStr);
                    } catch (Exception e) { log.warn("send single ws error", e); }
                }
            } catch (Exception e) {
                // ignore
            }
        }
        return Result.success("invited");
    }

    @PostMapping("/{id}/applyJoin")
    public Result applyJoin(@PathVariable Integer id, @RequestBody(required = false) java.util.Map<String, String> params) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        
        // 检查是否已经是成员
        if (imRoomUserService.isMember(id, user.getId())) {
            return Result.error("您已经是该房间成员");
        }

        User owner = userDao.selectByPrimaryKey(room.getOwnerId());
        if (owner == null) return Result.error("房主不存在");

        String reason = params != null ? params.get("reason") : "";

        // 发送申请消息给房主
        ImSingle msg = new ImSingle();
        msg.setFromuser(user.getRole() + "_" + user.getName());
        msg.setFromavatar(user.getAvatar());
        msg.setTouser(owner.getRole() + "_" + owner.getName());
        msg.setToavatar(owner.getAvatar());
        // content 包含房间信息
        msg.setContent(JSONUtil.toJsonStr(Dict.create()
            .set("roomId", room.getId())
            .set("roomName", room.getName())
            .set("roomNo", room.getRoomNo())
            .set("applicantId", user.getId())
            .set("applicantName", user.getName())
            .set("reason", reason)
        ));
        msg.setType("apply_join");
        msg.setTime(DateUtil.now());
        msg.setReaded(0);
        imSingleService.add(msg);

        // 通过单聊 WebSocket 推送给房主
        try {
            String jsonStr = JSONUtil.toJsonStr(msg);
            for (java.util.Map.Entry<String, jakarta.websocket.Session> entry : com.example.common.WebSocketSingleServer.sessionMap.entrySet()) {
                try {
                    entry.getValue().getBasicRemote().sendText(jsonStr);
                } catch (Exception e) { log.warn("send single ws error", e); }
            }
        } catch (Exception e) {
            // ignore
        }
        
        return Result.success("申请已发送");
    }

    @PostMapping("/{id}/approveJoin")
    public Result approveJoin(@PathVariable Integer id, @RequestBody java.util.Map<String, Object> params) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        if (!room.getOwnerId().equals(user.getId())) {
            return Result.error("只有房主可以批准加入");
        }

        Integer applicantId = (Integer) params.get("applicantId");
        Integer messageId = (Integer) params.get("messageId");
        
        if (applicantId == null) return Result.error("申请人ID不能为空");

        if (!imRoomUserService.isMember(id, applicantId)) {
            imRoomUserService.addMember(id, applicantId);
        }
        
        if (messageId != null) {
            imSingleService.markAsRead(messageId);
        }
        
        // 通知房间内在线的会话成员更新成员列表
        try {
            java.util.List<com.example.entity.ImRoomUser> list = imRoomUserService.listByRoom(id);
            java.util.List<com.example.entity.User> users = new java.util.ArrayList<>();
            if (list != null) {
                for (com.example.entity.ImRoomUser ru : list) {
                    com.example.entity.User u = userDao.selectByPrimaryKey(ru.getUserId());
                    if (u != null) users.add(u);
                }
            }
            Set<jakarta.websocket.Session> sessions = com.example.common.WebSocketServer.roomSessions.get(id);
            if (sessions != null) {
                String payload = cn.hutool.json.JSONUtil.toJsonStr(cn.hutool.core.lang.Dict.create().set("roomId", id).set("users", users));
                for (jakarta.websocket.Session s : sessions) {
                    try { s.getBasicRemote().sendText(payload); } catch (Exception ex) {}
                }
            }
        } catch (Exception ex) {
            // ignore
        }

        // 通知申请人 (发送一条单聊消息告知已通过)
        User applicant = userDao.selectByPrimaryKey(applicantId);
        if (applicant != null) {
             ImSingle msg = new ImSingle();
             msg.setFromuser(user.getRole() + "_" + user.getName());
             msg.setFromavatar(user.getAvatar());
             msg.setTouser(applicant.getRole() + "_" + applicant.getName());
             msg.setToavatar(applicant.getAvatar());
             msg.setContent("您申请加入群聊【" + room.getName() + "】已通过");
             msg.setType("agree_join");
             msg.setTime(DateUtil.now());
             msg.setReaded(0);
             imSingleService.add(msg);
             // 推送
             try {
                String jsonStr = JSONUtil.toJsonStr(msg);
                for (java.util.Map.Entry<String, jakarta.websocket.Session> entry : com.example.common.WebSocketSingleServer.sessionMap.entrySet()) {
                    try { entry.getValue().getBasicRemote().sendText(jsonStr); } catch (Exception e) {}
                }
             } catch (Exception e) {}
        }

        return Result.success("已批准");
    }


    @PostMapping("/{id}/accept")
    public Result accept(@PathVariable Integer id) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        // 将用户加入持久化成员表
        if (!imRoomUserService.isMember(id, user.getId())) {
            try {
                imRoomUserService.addMember(id, user.getId());
            } catch (Exception e) {
                log.error("accept: failed to add member user={} roomId={}", user.getId(), id, e);
                return Result.error("加入房间失败: " + e.getMessage());
            }
        }

        // 通知房间内在线的会话成员更新成员列表
        try {
            java.util.List<com.example.entity.ImRoomUser> list = imRoomUserService.listByRoom(id);
            java.util.List<com.example.entity.User> users = new java.util.ArrayList<>();
            if (list != null) {
                for (com.example.entity.ImRoomUser ru : list) {
                    com.example.entity.User u = userDao.selectByPrimaryKey(ru.getUserId());
                    if (u != null) users.add(u);
                }
            }
            Set<jakarta.websocket.Session> sessions = com.example.common.WebSocketServer.roomSessions.get(id);
            if (sessions != null) {
                String payload = cn.hutool.json.JSONUtil.toJsonStr(cn.hutool.core.lang.Dict.create().set("roomId", id).set("users", users));
                for (jakarta.websocket.Session s : sessions) {
                    try { s.getBasicRemote().sendText(payload); } catch (Exception ex) {}
                }
            }
        } catch (Exception ex) {
            // ignore
        }

        // 返回当前用户的房间列表，避免客户端再单独请求 /imRoom/my
        java.util.List<Integer> roomIds = imRoomUserService.listRoomIdsByUser(user.getId());
        java.util.List<ImRoom> rooms = new java.util.ArrayList<>();
        if (roomIds != null) {
            for (Integer rid : roomIds) {
                ImRoom r = imRoomService.findById(rid);
                if (r != null) rooms.add(r);
            }
        }
        return Result.success(rooms);
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        if (!room.getOwnerId().equals(user.getId())) {
            return Result.error("只有房主可删除房间");
        }
        // 删除成员记录
        imRoomUserService.removeAllMembers(id);
        // 删除房间
        imRoomService.deleteRoom(id);
        return Result.success("deleted");
    }

    @GetMapping("/my")
    public Result myRooms() {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        log.info("myRooms called by user={}, id={}", user.getName(), user.getId());
        java.util.List<Integer> roomIds = imRoomUserService.listRoomIdsByUser(user.getId());
        log.info("myRooms: user {} has {} roomIds: {}", user.getName(), (roomIds == null ? 0 : roomIds.size()), roomIds);
        java.util.List<ImRoom> rooms = new java.util.ArrayList<>();
        if (roomIds != null) {
            for (Integer rid : roomIds) {
                ImRoom r = imRoomService.findById(rid);
                if (r != null) rooms.add(r);
            }
        } else {
            log.info("myRooms: found no roomIds for userId={}", user.getId());
        }
        return Result.success(rooms);
    }

    @GetMapping("/byOwnerName/{name}")
    public Result roomsByOwnerName(@PathVariable String name) {
        if (name == null || name.trim().isEmpty()) return Result.error("empty name");
        try {
            com.example.entity.User u = userDao.findByName(name);
            if (u == null) return Result.success(new java.util.ArrayList<>());
            java.util.List<com.example.entity.ImRoom> all = imRoomService.findAll();
            java.util.List<com.example.entity.ImRoom> res = new java.util.ArrayList<>();
            for (com.example.entity.ImRoom r : all) {
                if (r != null && r.getOwnerId() != null && r.getOwnerId().equals(u.getId())) {
                    res.add(r);
                }
            }
            log.info("roomsByOwnerName: found {} rooms for owner {} (id={})", res.size(), name, u.getId());
            return Result.success(res);
        } catch (Exception e) {
            log.error("roomsByOwnerName error", e);
            return Result.error("查询出错");
        }
    }

    @GetMapping("/byRoomNo/{roomNo}")
    public Result byRoomNo(@PathVariable Integer roomNo) {
        if (roomNo == null) return Result.error("房间号无效");
        ImRoom r = imRoomService.findByRoomNo(roomNo);
        if (r == null) return Result.error("未找到该房间");
        return Result.success(r);
    }

    @PostMapping("/joinByRoomNo/{roomNo}")
    public Result joinByRoomNo(@PathVariable Integer roomNo, @RequestBody(required = false) ImRoom req) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findByRoomNo(roomNo);
        if (room == null) return Result.error("房间不存在");
        if (Boolean.TRUE.equals(room.getIsPrivate())) {
            String code = req == null ? null : req.getInviteCode();
            if (code == null || !code.equals(room.getInviteCode())) {
                return Result.error("私有房间需要正确的 inviteCode");
            }
        }
        // persist membership with existing logic
        if (!imRoomUserService.isMember(room.getId(), user.getId())) {
            try {
                imRoomUserService.addMember(room.getId(), user.getId());
            } catch (Exception e) {
                log.error("joinByRoomNo: failed to add member user={} roomNo={} error={}", user.getId(), roomNo, e.getMessage());
                return Result.error("加入房间失败: " + e.getMessage());
            }
        }
        return Result.success("joined");
    }

    // DEBUG: return all rooms and members for troubleshooting (do not expose in production)
    @GetMapping("/debug/allRoomsWithMembers")
    public Result debugAllRoomsWithMembers() {
        try {
            java.util.List<com.example.entity.ImRoom> all = imRoomService.findAll();
            java.util.List<java.util.Map<String,Object>> out = new java.util.ArrayList<>();
            for (com.example.entity.ImRoom r : all) {
                java.util.Map<String,Object> m = new java.util.HashMap<>();
                m.put("room", r);
                java.util.List<com.example.entity.ImRoomUser> list = imRoomUserService.listByRoom(r.getId());
                java.util.List<com.example.entity.User> users = new java.util.ArrayList<>();
                if (list != null) {
                    for (com.example.entity.ImRoomUser ru : list) {
                        com.example.entity.User u = userDao.selectByPrimaryKey(ru.getUserId());
                        if (u != null) users.add(u);
                    }
                }
                m.put("members", users);
                out.add(m);
            }
            return Result.success(out);
        } catch (Exception e) {
            log.error("debugAllRoomsWithMembers error", e);
            return Result.error("查询失败");
        }
    }

    @GetMapping("/debug/checkRoomIntegrity/{id}")
    public Result debugCheckRoomIntegrity(@PathVariable Integer id) {
        try {
            java.util.Map<String, Object> out = new java.util.HashMap<>();
            ImRoom r = imRoomService.findById(id);
            out.put("room", r);
            java.util.List<com.example.entity.ImRoomUser> list = imRoomUserService.listByRoom(id);
            out.put("roomUserCount", list == null ? 0 : list.size());
            java.util.List<com.example.entity.User> users = new java.util.ArrayList<>();
            if (list != null) {
                for (com.example.entity.ImRoomUser ru : list) {
                    com.example.entity.User u = userDao.selectByPrimaryKey(ru.getUserId());
                    if (u != null) users.add(u);
                }
            }
            out.put("members", users);
            // current user
            User cur = JwtTokenUtils.getCurrentUser();
            if (cur != null) {
                out.put("currentUser", cur);
                java.util.List<Integer> his = imRoomUserService.listRoomIdsByUser(cur.getId());
                out.put("myRoomIds", his);
                out.put("isCurrentUserMember", imRoomUserService.isMember(id, cur.getId()));
            }
            return Result.success(out);
        } catch (Exception e) {
            log.error("debugCheckRoomIntegrity error", e);
            return Result.error("检测失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/members")
    public Result members(@PathVariable Integer id) {
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        java.util.List<com.example.entity.ImRoomUser> list = imRoomUserService.listByRoom(id);
        java.util.List<com.example.entity.User> users = new java.util.ArrayList<>();
        if (list != null) {
            for (com.example.entity.ImRoomUser ru : list) {
                com.example.entity.User u = userDao.selectByPrimaryKey(ru.getUserId());
                if (u != null) users.add(u);
            }
        }
        return Result.success(users);
    }

    @PostMapping("/{id}/transfer")
    public Result transfer(@PathVariable Integer id, @RequestBody Integer newOwnerId) {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("未登录");
        ImRoom room = imRoomService.findById(id);
        if (room == null) return Result.error("房间不存在");
        if (!room.getOwnerId().equals(user.getId())) {
            return Result.error("只有房主可转让房主权限");
        }
        // 要求新房主必须是房间成员
        if (!imRoomUserService.isMember(id, newOwnerId)) return Result.error("新房主必须是房间成员");
        imRoomService.updateOwner(id, newOwnerId);
        return Result.success("transferred");
    }
}
