package com.example.dao;

import com.example.entity.RbacUserRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface RbacUserRoleDao extends Mapper<RbacUserRole> {

    @Select("select role_id from rbac_user_role where user_id = #{userId}")
    List<Integer> findRoleIdsByUserId(@Param("userId") Integer userId);

    @Delete("delete from rbac_user_role where user_id = #{userId}")
    void deleteByUserId(@Param("userId") Integer userId);
}
