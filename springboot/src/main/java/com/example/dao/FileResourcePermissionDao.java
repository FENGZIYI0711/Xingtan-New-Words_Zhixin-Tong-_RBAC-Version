package com.example.dao;

import com.example.entity.FileResourcePermission;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface FileResourcePermissionDao extends Mapper<FileResourcePermission> {

    @Select("select frp.*, r.code as roleCode, r.name as roleName, p.code as permissionCode, p.name as permissionName " +
            "from file_resource_permission frp " +
            "join rbac_role r on frp.role_id = r.id " +
            "join rbac_permission p on frp.permission_id = p.id " +
            "where frp.resource_id = #{resourceId} " +
            "order by r.id, p.id")
    List<FileResourcePermission> findByResourceId(@Param("resourceId") Integer resourceId);

    @Select("select count(*) from file_resource_permission where resource_id = #{resourceId}")
    Integer countByResourceId(@Param("resourceId") Integer resourceId);

    @Delete("delete from file_resource_permission where resource_id = #{resourceId}")
    void deleteByResourceId(@Param("resourceId") Integer resourceId);
}
