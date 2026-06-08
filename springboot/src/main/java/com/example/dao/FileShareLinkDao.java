package com.example.dao;

import com.example.entity.FileShareLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface FileShareLinkDao extends Mapper<FileShareLink> {

    @Select("select fsl.*, fr.name as resourceName, u.name as creatorName " +
            "from file_share_link fsl " +
            "left join file_resource fr on fsl.resource_id = fr.id " +
            "left join `user` u on fsl.created_by = u.id " +
            "where fsl.token = #{token} limit 1")
    FileShareLink findByToken(@Param("token") String token);

    @Select("select fsl.*, fr.name as resourceName, u.name as creatorName " +
            "from file_share_link fsl " +
            "left join file_resource fr on fsl.resource_id = fr.id " +
            "left join `user` u on fsl.created_by = u.id " +
            "where fsl.resource_id = #{resourceId} " +
            "order by fsl.created_at desc, fsl.id desc")
    List<FileShareLink> findByResourceId(@Param("resourceId") Integer resourceId);

    @Update("update file_share_link set enabled = 0 where id = #{id}")
    int disableById(@Param("id") Integer id);

    @Update("update file_share_link set download_count = download_count + 1 where id = #{id}")
    int incrementDownloadCount(@Param("id") Integer id);

    @Delete("delete from file_share_link where resource_id = #{resourceId}")
    int deleteByResourceId(@Param("resourceId") Integer resourceId);
}
