package com.example.dao;

import com.example.entity.FileResource;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface FileResourceDao extends Mapper<FileResource> {

    @Select("<script>" +
            "select fr.*, u.name as ownerName from file_resource fr " +
            "left join `user` u on fr.owner_id = u.id " +
            "where fr.deleted = 0 " +
            "<choose>" +
            "<when test='parentId == null'>and fr.parent_id is null </when>" +
            "<otherwise>and fr.parent_id = #{parentId} </otherwise>" +
            "</choose>" +
            "order by case when fr.type = 'FOLDER' then 0 else 1 end, fr.name asc" +
            "</script>")
    List<FileResource> findChildren(@Param("parentId") Integer parentId);

    @Select("select fr.*, u.name as ownerName from file_resource fr left join `user` u on fr.owner_id = u.id where fr.id = #{id} and fr.deleted = 0 limit 1")
    FileResource findActiveById(@Param("id") Integer id);

    @Select("select count(*) from file_resource where deleted = 0 and type = 'FILE'")
    Integer countActiveFiles();

    @Select("select fr.*, u.name as ownerName from file_resource fr left join `user` u on fr.owner_id = u.id where fr.id = #{id} limit 1")
    FileResource findAnyById(@Param("id") Integer id);

    @Select("select fr.*, u.name as ownerName from file_resource fr " +
            "left join `user` u on fr.owner_id = u.id " +
            "where fr.deleted = 1 " +
            "order by fr.updated_at desc, fr.id desc")
    List<FileResource> findTrash();

    @Select("select fr.*, u.name as ownerName from file_resource fr " +
            "left join `user` u on fr.owner_id = u.id " +
            "where fr.parent_id = #{parentId} " +
            "order by case when fr.type = 'FOLDER' then 0 else 1 end, fr.name asc")
    List<FileResource> findChildrenAny(@Param("parentId") Integer parentId);
}
