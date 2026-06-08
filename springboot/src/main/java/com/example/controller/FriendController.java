package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.User;
import com.example.entity.ImSingle;
import com.example.service.FriendService;
import com.example.service.ImSingleService;
import com.example.dao.UserDao;
import cn.hutool.core.date.DateUtil;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/friend")
public class FriendController {

    @Resource
    private FriendService friendService;
    @Resource
    private ImSingleService imSingleService;
    @Resource
    private UserDao userDao;

    @PostMapping("/add")
    public Result add(@RequestBody Map<String, String> params) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        String studentId = params.get("studentId");
        if (studentId == null || studentId.isEmpty()) {
            return Result.error("请输入学号/工号");
        }
        
        User targetUser = userDao.findByStudentId(studentId);
        if (targetUser == null) {
            return Result.error("未找到该用户");
        }
        if (targetUser.getId().equals(currentUser.getId())) {
            return Result.error("不能添加自己为好友");
        }
        
        List<User> friends = friendService.getFriends(currentUser.getId());
        for(User u : friends) {
            if(u.getId().equals(targetUser.getId())) {
                return Result.error("该用户已经是您的好友");
            }
        }

        // Send request
        ImSingle msg = new ImSingle();
        msg.setFromuser(currentUser.getRole() + "_" + currentUser.getName());
        msg.setFromavatar(currentUser.getAvatar());
        msg.setTouser(targetUser.getRole() + "_" + targetUser.getName());
        msg.setToavatar(targetUser.getAvatar());
        msg.setContent("请求添加您为好友");
        msg.setType("apply_friend");
        msg.setTime(DateUtil.now());
        msg.setReaded(0);
        imSingleService.add(msg);
        
        // Push via WebSocket
        try {
            String jsonStr = cn.hutool.json.JSONUtil.toJsonStr(msg);
            for (java.util.Map.Entry<String, jakarta.websocket.Session> entry : com.example.common.WebSocketSingleServer.sessionMap.entrySet()) {
                try {
                    entry.getValue().getBasicRemote().sendText(jsonStr);
                } catch (Exception e) { }
            }
        } catch (Exception e) { }

        return Result.success("好友申请已发送");
    }

    @PostMapping("/approve")
    public Result approve(@RequestBody Map<String, Object> params) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) return Result.error("未登录");
        
        Integer applicantId = (Integer) params.get("applicantId");
        Integer messageId = (Integer) params.get("messageId");

        if (applicantId == null) return Result.error("申请人ID不能为空");

        try {
            friendService.add(currentUser.getId(), applicantId);
            if (messageId != null) {
                imSingleService.markAsRead(messageId);
            }
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }

        User applicant = userDao.selectByPrimaryKey(applicantId);
        if (applicant != null) {
            // Send notification back
            ImSingle msg = new ImSingle();
            msg.setFromuser(currentUser.getRole() + "_" + currentUser.getName());
            msg.setFromavatar(currentUser.getAvatar());
            msg.setTouser(applicant.getRole() + "_" + applicant.getName());
            msg.setToavatar(applicant.getAvatar());
            msg.setContent("我已同意您的好友申请");
            msg.setType("agree_friend");
            msg.setTime(DateUtil.now());
            msg.setReaded(0);
            imSingleService.add(msg);
            
            // Push
            try {
                String jsonStr = cn.hutool.json.JSONUtil.toJsonStr(msg);
                for (java.util.Map.Entry<String, jakarta.websocket.Session> entry : com.example.common.WebSocketSingleServer.sessionMap.entrySet()) {
                    try { entry.getValue().getBasicRemote().sendText(jsonStr); } catch (Exception e) {}
                }
            } catch (Exception e) {}
        }

        return Result.success();
    }

    @GetMapping
    public Result getFriends() {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        List<User> friends = friendService.getFriends(currentUser.getId());
        return Result.success(friends);
    }

    @DeleteMapping("/{friendId}")
    public Result delete(@PathVariable Integer friendId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        friendService.delete(currentUser.getId(), friendId);
        return Result.success();
    }
}
