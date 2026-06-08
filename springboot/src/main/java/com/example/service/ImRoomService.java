package com.example.service;

import com.example.dao.ImRoomDao;
import com.example.entity.ImRoom;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

@Service
public class ImRoomService {

    @Resource
    private ImRoomDao imRoomDao;

    public ImRoom create(ImRoom room) {
        int ret = imRoomDao.insertSelective(room);
        try {
            org.slf4j.LoggerFactory.getLogger(ImRoomService.class).info("ImRoom.create: insert returned rows={} id={} name={}", ret, room.getId(), room.getName());
        } catch (Exception e) {
        }
        return room;
    }

    public ImRoom findById(Integer id) {
        return imRoomDao.selectByPrimaryKey(id);
    }

    public ImRoom findByOwnerAndName(Integer ownerId, String name) {
        return imRoomDao.findByOwnerAndName(ownerId, name);
    }

    public List<ImRoom> findAll() {
        return imRoomDao.selectAll();
    }

    public ImRoom findByRoomNo(Integer roomNo) {
        return imRoomDao.findByRoomNo(roomNo);
    }

    public void deleteRoom(Integer id) {
        // 删除房间
        imRoomDao.deleteByPrimaryKey(id);
    }

    public void updateOwner(Integer roomId, Integer newOwnerId) {
        ImRoom r = new ImRoom();
        r.setId(roomId);
        r.setOwnerId(newOwnerId);
        imRoomDao.updateByPrimaryKeySelective(r);
    }

    public void update(ImRoom room) {
        imRoomDao.updateByPrimaryKeySelective(room);
    }
}
