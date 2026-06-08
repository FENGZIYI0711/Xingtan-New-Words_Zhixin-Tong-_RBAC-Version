package com.example.dao;

import com.example.entity.User;
import com.example.entity.Params;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

@Repository
public interface UserDao extends Mapper<User> {

    List<User> findBySearch(@Param("params") Params params);

    @Select("select * from user where name = #{name} limit 1")
    User findByName(@Param("name") String name);

    @Select("select * from user where student_id = #{studentId} limit 1")
    User findByStudentId(@Param("studentId") String studentId);

    @Select("select * from user where email = #{email}")
    User selectByEmail(String email);

    @Select("select count(*) from user")
    Integer countAllUsers();

    // 通过证书CN查找已绑定用户，用于mTLS双向认证的CN→账号映射
    @Select("select * from user where cert_cn = #{cn} limit 1")
    User findByCertCn(@Param("cn") String cn);
}
