package com.example.dao;

import com.example.entity.RbacRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;
import java.util.Map;

@Repository
public interface RbacRoleDao extends Mapper<RbacRole> {

    @Select("select * from rbac_role where code = #{code} limit 1")
    RbacRole findByCode(@Param("code") String code);

    @Select("select * from rbac_role order by id")
    List<RbacRole> findAllOrdered();

    @Select("select r.* from rbac_role r join rbac_user_role ur on r.id = ur.role_id where ur.user_id = #{userId} and r.enabled = 1 order by r.id")
    List<RbacRole> findByUserId(@Param("userId") Integer userId);

    @Select("select count(*) from rbac_role where enabled = 1")
    Integer countEnabledRoles();

    @Select("select r.id as roleId, r.code as roleCode, r.name as roleName, count(rp.permission_id) as permissionCount " +
            "from rbac_role r " +
            "left join rbac_role_permission rp on r.id = rp.role_id " +
            "where r.enabled = 1 " +
            "group by r.id, r.code, r.name " +
            "order by permissionCount desc, r.id asc")
    List<Map<String, Object>> findPermissionDistribution();
}
