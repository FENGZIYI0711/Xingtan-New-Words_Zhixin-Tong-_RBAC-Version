package com.example.controller;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.AutoLog;
import com.example.common.CaptureConfig;
import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.User;
import com.example.entity.Params;
import com.example.service.UserService;
import com.example.utils.EmailUtils;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

import com.example.utils.PasswordUtils;

@CrossOrigin
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    @AutoLog("用户登录")
    @PostMapping("/login")
    public Result login(@RequestBody User user, @RequestParam String key) {
        String value = CaptureConfig.get(key);
        if (ObjectUtil.isEmpty(user.getVerCode())) {
            return Result.error("请输入验证码");
        }
        if (value == null || !user.getVerCode().toLowerCase().equals(value)) {
            // 验证失败移除缓存中的验证码
            CaptureConfig.remove(key);
            return Result.error("验证码不正确");
        }
        User loginUser = userService.login(user);
        return Result.success(loginUser);
    }

    @AutoLog("修改密码")
    @PostMapping("/password")
    public Result updatePassword(@RequestBody User user) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(currentUser)) {
            return Result.error("token验证失效，请重新登陆");
        }
        if (!PasswordUtils.matches(user.getPassword(), currentUser.getPassword())) {
            return Result.error("原密码输入错误");
        }
        currentUser.setPassword(PasswordUtils.encode(user.getNewPassword()));
        userService.update(currentUser);
        return Result.success();
    }

    @AutoLog("用户注册")
    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        userService.add(user);
        return Result.success();
    }

    @PostMapping
    public Result save(@RequestBody User user) {
        if (user.getPhone() != null && user.getPhone().length() != 11) {
            return Result.error("手机号必须为11位");
        }
        if (user.getId() == null) {
            userService.add(user);
        } else {
            userService.update(user);
        }
        return Result.success();
    }

    @GetMapping
    public Result findAll() {
        List<User> list = userService.findAll();
        return Result.success(list);
    }

    @GetMapping("/search")
    public Result findBySearch(Params params) {
        PageInfo<User> info = userService.findBySearch(params);
        return Result.success(info);
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        userService.delete(id);
        return Result.success();
    }

    /**
     * 邮箱验证
     */
    @GetMapping("/sendEmailCode/{email}")
    public Result sendEmailCode(@PathVariable String email) {
        EmailUtils.sendEmailCode(email, "账号登录验证");
        return Result.success();
    }

    @PostMapping("/emailRegister")
    public Result emailRegister(@RequestBody User user) {
        userService.emailRegister(user);
        return Result.success();
    }

    @PostMapping("/resetPassword")
    public Result resetPassword(@RequestBody User user) {
        userService.resetPassword(user);
        return Result.success();
    }
}
