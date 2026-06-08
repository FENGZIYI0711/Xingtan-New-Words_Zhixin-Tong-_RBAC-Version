package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.JwtTokenUtils;
import com.example.dao.UserDao;
import com.example.entity.User;
import com.example.entity.Params;
import com.example.exception.CustomException;
import com.example.utils.EmailUtils;
import com.example.utils.PasswordUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

@Service
public class UserService {

    @Resource
    private UserDao userDao;

    @Resource
    private LoginAttemptService loginAttemptService;

    public List<User> findAll() {
        return userDao.selectAll();
    }

    public PageInfo<User> findBySearch(Params params) {
        PageHelper.startPage(params.getPageNum(), params.getPageSize());
        List<User> list = userDao.findBySearch(params);
        return PageInfo.of(list);
    }

    public void add(User admin) {
        if (admin.getName() == null || "".equals(admin.getName())) {
            throw new CustomException("用户名不能为空");
        }
        if (admin.getStudentId() == null || "".equals(admin.getStudentId())) {
            throw new CustomException("学号/工号不能为空");
        }
        User user = userDao.findByName(admin.getName());
        if (user != null) {
            throw new CustomException("该用户名已存在，请更换用户名");
        }
        User userByStudentId = userDao.findByStudentId(admin.getStudentId());
        if (userByStudentId != null) {
            throw new CustomException("该学号/工号已存在，请更换");
        }
        admin.setPassword(PasswordUtils.encode(admin.getPassword()));
        if (ObjectUtil.isEmpty(admin.getAvatar())) {
            admin.setAvatar("/files/qy-default.png");
        }
        userDao.insertSelective(admin);
    }

    public void update(User user) {
        if (user.getPassword() != null && !user.getPassword().startsWith("$2")) {
            user.setPassword(PasswordUtils.encode(user.getPassword()));
        }
        userDao.updateByPrimaryKeySelective(user);
    }

    public void delete(Integer id) {
        userDao.deleteByPrimaryKey(id);
    }

    public User login(User admin) {
        if (admin.getStudentId() == null || "".equals(admin.getStudentId())) {
            throw new CustomException("学号/工号不能为空");
        }
        if (admin.getPassword() == null || "".equals(admin.getPassword())) {
            throw new CustomException("密码不能为空");
        }

        String studentId = admin.getStudentId();
        loginAttemptService.checkLocked(studentId);

        User user = userDao.findByStudentId(studentId);
        
        // 修复：登录失败时立即返回
        if (user == null || !PasswordUtils.matches(admin.getPassword(), user.getPassword())) {
            loginAttemptService.loginFailed(studentId);
            throw new CustomException("学号/工号或密码输入错误");
        }

        // 登录成功，清除失败计数
        loginAttemptService.loginSucceeded(studentId);
        
        String token = JwtTokenUtils.genToken(user.getId().toString());
        user.setToken(token);
        return user;
    }

    public User findById(Integer id) {
        return userDao.selectByPrimaryKey(id);
    }

    public void emailRegister(User user) {
        EmailUtils.validateCode(user.getEmail(), user.getCode());
        this.add(user);
    }

    public void resetPassword(User user) {
        EmailUtils.validateCode(user.getEmail(), user.getCode());
        User dbUser = userDao.selectByEmail(user.getEmail());
        if (dbUser == null) {
            throw new CustomException("该邮箱未注册");
        }
        dbUser.setPassword(PasswordUtils.encode(user.getNewPassword()));
        userDao.updateByPrimaryKeySelective(dbUser);
    }
}
