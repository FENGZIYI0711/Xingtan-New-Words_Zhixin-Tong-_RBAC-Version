package com.example.dao;

import com.example.entity.Friend;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface FriendMapper extends Mapper<Friend> {

    @Select("select * from friend where user_id = #{userId} and friend_id = #{friendId}")
    Friend findByUserIdAndFriendId(@Param("userId") Integer userId, @Param("friendId") Integer friendId);

    @Select("select * from friend where user_id = #{userId}")
    List<Friend> findByUserId(Integer userId);
}
