package com.example.dao;

import com.example.entity.ImGroup;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface ImGroupDao extends Mapper<ImGroup> {

	List<ImGroup> findBySearch(@Param("search") ImGroup search);

	@Select("select * from imgroup where room_id = #{roomId} order by id")
	List<ImGroup> findByRoomId(@Param("roomId") Integer roomId);

	@Select("select count(*) from imgroup where id > #{lastReadId}")
	Integer countUnread(@Param("lastReadId") Integer lastReadId);

	@Select("select max(id) from imgroup")
	Integer findMaxId();

	@Select("select max(id) from imgroup where room_id = #{roomId}")
	Integer findMaxIdByRoom(@Param("roomId") Integer roomId);
}
