package com.example.dao;

import com.example.entity.ImRoom;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

@Repository
public interface ImRoomDao extends Mapper<ImRoom> {
	@org.apache.ibatis.annotations.Select("select * from im_room where owner_id = #{ownerId} and name = #{name} limit 1")
	ImRoom findByOwnerAndName(@org.apache.ibatis.annotations.Param("ownerId") Integer ownerId, @org.apache.ibatis.annotations.Param("name") String name);

	@org.apache.ibatis.annotations.Select("select * from im_room where room_no = #{roomNo} limit 1")
	ImRoom findByRoomNo(@org.apache.ibatis.annotations.Param("roomNo") Integer roomNo);

}
