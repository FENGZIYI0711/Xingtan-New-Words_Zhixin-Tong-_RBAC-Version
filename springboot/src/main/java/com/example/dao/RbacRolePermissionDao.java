package com.example.dao;

import com.example.entity.RbacRolePermission;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface RbacRolePermissionDao extends Mapper<RbacRolePermission> {

    @Select("select permission_id from rbac_role_permission where role_id = #{roleId}")
    List<Integer> findPermissionIdsByRoleId(@Param("roleId") Integer roleId);

    @Delete("delete from rbac_role_permission where role_id = #{roleId}")
    void deleteByRoleId(@Param("roleId") Integer roleId);
}
