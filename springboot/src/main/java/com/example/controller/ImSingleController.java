package com.example.controller;

import cn.hutool.core.lang.Dict;
import com.example.common.Result;
import com.example.entity.ImSingle;
import com.example.service.ImSingleService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
*  描述：单人聊天相关接口
*/
@RestController
@RequestMapping(value = "/imsingle")
public class ImSingleController {

    @Resource
    private ImSingleService imSingleService;

    /**
     * 查询所有消息
     */
    @GetMapping
    public Result findByFromUsername(@RequestParam String fromUser, @RequestParam String toUser) {
        List<ImSingle> all = imSingleService.findByUsername(fromUser, toUser);
        return Result.success(all);
    }

    /**
     * 查询通知消息
     */
    @GetMapping("/notifications")
    public Result findNotifications(@RequestParam String toUser) {
        List<ImSingle> list = imSingleService.findNotifications(toUser);
        return Result.success(list);
    }

    /**
     * 查询未读消息数量
     * @return 未读消息数量
     */
    @GetMapping("/unReadNums")
    public Result findUnReadNums(@RequestParam String toUsername) {
        Dict dict = imSingleService.findUnReadNums(toUsername);
        return Result.success(dict);
    }

    @PostMapping("/recall/{id}")
    public Result recall(@PathVariable Integer id) {
        imSingleService.recall(id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        imSingleService.delete(id);
        return Result.success();
    }

    @PostMapping("/read/{id}")
    public Result read(@PathVariable Integer id) {
        imSingleService.markAsRead(id);
        return Result.success();
    }

}
