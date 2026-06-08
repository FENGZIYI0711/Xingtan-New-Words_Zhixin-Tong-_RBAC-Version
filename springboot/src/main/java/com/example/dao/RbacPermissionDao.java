package com.example.dao;

import com.example.entity.RbacPermission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface RbacPermissionDao extends Mapper<RbacPermission> {

    @Select("select * from rbac_permission where code = #{code} limit 1")
    RbacPermission findByCode(@Param("code") String code);

    @Select("select * from rbac_permission order by resource_type, action, id")
    List<RbacPermission> findAllOrdered();

    @Select("select p.* from rbac_permission p join rbac_role_permission rp on p.id = rp.permission_id where rp.role_id = #{roleId} order by p.resource_type, p.action, p.id")
    List<RbacPermission> findByRoleId(@Param("roleId") Integer roleId);

    @Select("select distinct p.* from rbac_permission p join rbac_role_permission rp on p.id = rp.permission_id join rbac_user_role ur on rp.role_id = ur.role_id join rbac_role r on r.id = ur.role_id where ur.user_id = #{userId} and r.enabled = 1 order by p.resource_type, p.action, p.id")
    List<RbacPermission> findByUserId(@Param("userId") Integer userId);

    @Select("select count(*) from rbac_permission")
    Integer countAllPermissions();
}
