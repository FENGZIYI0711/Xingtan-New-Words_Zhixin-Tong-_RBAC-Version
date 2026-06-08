package com.example.dao;

import com.example.entity.FileAccessLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface FileAccessLogDao extends Mapper<FileAccessLog> {

    @Select("select * from file_access_log order by id desc")
    List<FileAccessLog> findAllOrdered();

    @Select("select count(*) from file_access_log where time like concat(date_format(now(), '%Y-%m-%d'), '%')")
    Integer countTodayVisits();

    @Select("select count(*) from file_access_log where allowed = 0")
    Integer countDeniedVisits();

    @Select("select count(*) from file_access_log where allowed = 0 and time like concat(date_format(now(), '%Y-%m-%d'), '%')")
    Integer countTodayDeniedVisits();

    @Select("select * from file_access_log order by id desc limit #{limit}")
    List<FileAccessLog> findRecent(@Param("limit") Integer limit);

    // 查上一条日志，用于哈希链的 previous_hash 串联
    @Select("select * from file_access_log order by id desc limit 1")
    FileAccessLog findLast();

    @Select("select * from file_access_log where id < #{id} order by id desc limit 1")
    FileAccessLog findPrevious(@Param("id") Integer id);
}
