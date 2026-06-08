package com.example.service;

import com.example.dao.FriendMapper;
import com.example.dao.UserDao;
import com.example.entity.Friend;
import com.example.entity.User;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tk.mybatis.mapper.entity.Example;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@Service
public class FriendService {

    @Resource
    private FriendMapper friendMapper;

    @Resource
    private UserDao userDao;

    @Transactional
    public void add(Integer userId, String studentId) {
        try {
            // 1. Find the friend by studentId
            User friendUser = userDao.findByStudentId(studentId);
            if (friendUser == null) {
                throw new CustomException("未找到该用户");
            }
            add(userId, friendUser.getId());
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new CustomException("添加好友失败: " + e.getMessage());
        }
    }

    @Transactional
    public void add(Integer userId, Integer friendId) {
        try {
            if (userId.equals(friendId)) {
                throw new CustomException("不能添加自己为好友");
            }

            // Check if already friends
            Example example = new Example(Friend.class);
            example.createCriteria().andEqualTo("userId", userId).andEqualTo("friendId", friendId);
            List<Friend> friends = friendMapper.selectByExample(example);
            
            if (friends != null && !friends.isEmpty()) {
                throw new CustomException("该用户已经是您的好友");
            }

            // Add friend (Two way)
            Friend friend = new Friend();
            friend.setUserId(userId);
            friend.setFriendId(friendId);
            friendMapper.insertSelective(friend);

            Example exampleReverse = new Example(Friend.class);
            exampleReverse.createCriteria().andEqualTo("userId", friendId).andEqualTo("friendId", userId);
            List<Friend> reverseFriends = friendMapper.selectByExample(exampleReverse);
            if (reverseFriends == null || reverseFriends.isEmpty()) {
                Friend reverse = new Friend();
                reverse.setUserId(friendId);
                reverse.setFriendId(userId);
                friendMapper.insertSelective(reverse);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new CustomException("添加好友失败: " + e.getMessage());
        }
    }

    public List<User> getFriends(Integer userId) {
        Example example = new Example(Friend.class);
        example.createCriteria().andEqualTo("userId", userId);
        List<Friend> friends = friendMapper.selectByExample(example);
        
        List<User> userList = new ArrayList<>();
        for (Friend f : friends) {
            User u = userDao.selectByPrimaryKey(f.getFriendId());
            if (u != null) {
                userList.add(u);
            }
        }
        return userList;
    }

    @Transactional
    public void delete(Integer userId, Integer friendId) {
        Example example1 = new Example(Friend.class);
        example1.createCriteria().andEqualTo("userId", userId).andEqualTo("friendId", friendId);
        friendMapper.deleteByExample(example1);

        Example example2 = new Example(Friend.class);
        example2.createCriteria().andEqualTo("userId", friendId).andEqualTo("friendId", userId);
        friendMapper.deleteByExample(example2);
    }
}
