package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.dao.ImRoomUserDao;
import com.example.entity.ImRoomUser;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

@Service
public class ImRoomUserService {

    @Resource
    private ImRoomUserDao imRoomUserDao;

    public ImRoomUser addMember(Integer roomId, Integer userId) {
        ImRoomUser r = new ImRoomUser();
        r.setRoomId(roomId);
        r.setUserId(userId);
        r.setJoinedAt(DateUtil.now());
        int ret = imRoomUserDao.insertSelective(r);
        org.slf4j.LoggerFactory.getLogger(ImRoomUserService.class).info("ImRoomUser.addMember: roomId={} userId={} insertedRows={} generatedId={}", roomId, userId, ret, r.getId());
        // If insertion failed, throw to allow upstream transaction to rollback and make failure explicit
        if (ret == 0) {
            throw new com.example.exception.CustomException("Failed to add member to room: roomId=" + roomId + " userId=" + userId);
        }
        if (r.getId() == null) {
            // If generated id is null, try to find the record by roomId/userId (fallback for DB driver issues)
            ImRoomUser found = imRoomUserDao.findByRoomAndUser(roomId, userId);
            if (found != null && found.getId() != null) {
                r.setId(found.getId());
            }
        }
        if (r.getId() == null) {
            throw new com.example.exception.CustomException("Failed to add member to room (id not returned): roomId=" + roomId + " userId=" + userId);
        }
        return r;
    }

    public void removeMember(Integer roomId, Integer userId) {
        ImRoomUser q = new ImRoomUser();
        q.setRoomId(roomId);
        q.setUserId(userId);
        imRoomUserDao.delete(q);
    }

    public void removeAllMembers(Integer roomId) {
        imRoomUserDao.deleteByRoomId(roomId);
    }

    public java.util.List<Integer> listRoomIdsByUser(Integer userId) {
        java.util.List<Integer> res = imRoomUserDao.findRoomIdsByUser(userId);
        org.slf4j.LoggerFactory.getLogger(ImRoomUserService.class).info("ImRoomUserService.listRoomIdsByUser: userId={} found {} roomIds", userId, (res == null ? 0 : res.size()));
        return res;
    }

    public boolean isMember(Integer roomId, Integer userId) {
        Integer c = imRoomUserDao.countByRoomAndUser(roomId, userId);
        return c != null && c > 0;
    }

    public List<ImRoomUser> listByRoom(Integer roomId) {
        return imRoomUserDao.findByRoomId(roomId);
    }
}
