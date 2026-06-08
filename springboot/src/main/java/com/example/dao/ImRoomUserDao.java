package com.example.dao;

import com.example.entity.ImRoomUser;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface ImRoomUserDao extends Mapper<ImRoomUser> {
    List<ImRoomUser> findByRoomId(Integer roomId);
    @org.apache.ibatis.annotations.Select("select * from im_room_user where room_id = #{roomId} and user_id = #{userId} limit 1")
    ImRoomUser findByRoomAndUser(@org.apache.ibatis.annotations.Param("roomId") Integer roomId, @org.apache.ibatis.annotations.Param("userId") Integer userId);
    Integer countByRoomAndUser(Integer roomId, Integer userId);
    List<Integer> findRoomIdsByUser(Integer userId);
    void deleteByRoomId(Integer roomId);
    void updateLastRead(@org.apache.ibatis.annotations.Param("roomId") Integer roomId, @org.apache.ibatis.annotations.Param("userId") Integer userId, @org.apache.ibatis.annotations.Param("msgId") Integer msgId);
    List<java.util.Map<String, Object>> getUnreadCounts(@org.apache.ibatis.annotations.Param("userId") Integer userId);
}
