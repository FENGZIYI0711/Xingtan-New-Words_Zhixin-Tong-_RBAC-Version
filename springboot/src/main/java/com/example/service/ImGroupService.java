package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.JwtTokenUtils;
import com.example.dao.ImGroupDao;
import com.example.dao.UserDao;
import com.example.entity.ImGroup;
import com.example.entity.User;
import com.example.exception.CustomException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

@Service
public class ImGroupService {

    @Resource
    private ImGroupDao imGroupDao;
    @Resource
    private UserDao userDao;
    @Resource
    private com.example.dao.ImRoomUserDao imRoomUserDao;

    public ImGroup add(ImGroup imGroup) {
        imGroupDao.insertSelective(imGroup);
        return imGroup;
    }

    public void delete(Integer id) {
        imGroupDao.deleteByPrimaryKey(id);
    }

    public void update(ImGroup imGroup) {
        imGroupDao.updateByPrimaryKeySelective(imGroup);
    }

    public ImGroup findById(Integer id) {
        return imGroupDao.selectByPrimaryKey(id);
    }

    public List<ImGroup> findAll() {
        return imGroupDao.findBySearch(null);
    }

    public List<ImGroup> findByRoomId(Integer roomId) {
        return imGroupDao.findByRoomId(roomId);
    }

    public com.github.pagehelper.PageInfo<ImGroup> findPageByRoom(Integer roomId, Integer pageNum, Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        java.util.List<ImGroup> list = imGroupDao.findByRoomId(roomId);
        return com.github.pagehelper.PageInfo.of(list);
    }

    public PageInfo<ImGroup> findPage(ImGroup search, Integer pageNum, Integer pageSize) {
        User user = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(user)) {
            throw new CustomException("token验证失效");
        }
        PageHelper.startPage(pageNum, pageSize);
        List<ImGroup> all = findByCondition(user, search);

        return PageInfo.of(all);
    }

        public List<ImGroup> findByCondition(User user, ImGroup search) {
                return imGroupDao.findBySearch(search);
        }

    public Integer getUnreadCount(Integer userId) {
        List<java.util.Map<String, Object>> counts = imRoomUserDao.getUnreadCounts(userId);
        int total = 0;
        if (counts != null) {
            for (java.util.Map<String, Object> map : counts) {
                Object val = map.get("unreadCount");
                if (val instanceof Number) {
                    total += ((Number) val).intValue();
                }
            }
        }
        return total;
    }

    public void updateRead(Integer userId) {
        Integer maxId = imGroupDao.findMaxId();
        if (maxId == null) {
            maxId = 0;
        }
        User user = new User();
        user.setId(userId);
        user.setLastReadGroupId(maxId);
        userDao.updateByPrimaryKeySelective(user);
    }

    public void updateRead(Integer roomId, Integer userId) {
        Integer maxId = imGroupDao.findMaxIdByRoom(roomId);
        if (maxId == null) maxId = 0;
        imRoomUserDao.updateLastRead(roomId, userId, maxId);
    }

    public List<java.util.Map<String, Object>> getUnreadCounts(Integer userId) {
        return imRoomUserDao.getUnreadCounts(userId);
    }
}