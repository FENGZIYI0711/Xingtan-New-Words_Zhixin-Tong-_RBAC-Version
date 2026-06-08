package com.example.controller;

import com.example.common.Result;
import com.example.entity.ImGroup;
import com.example.service.ImGroupService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;

/**
*  描述：群组聊天相关接口
*/
@RestController
@RequestMapping(value = "/imGroup")
public class ImGroupController {

    @Resource
    private ImGroupService imGroupService;
    @Resource
    private com.example.service.ImRoomUserService imRoomUserService;

    /**
     * 描述：新增
     */
    @PostMapping
    public Result add(@RequestBody ImGroup imGroup) {

        imGroupService.add(imGroup);
        return Result.success(imGroup);
    }

    /**
     * 描述：根据ID删除
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        imGroupService.delete(id);
        return Result.success();
    }

    /**
     * 描述：更新
     */
    @PutMapping
    public Result update(@RequestBody ImGroup imGroup) {

        imGroupService.update(imGroup);
        return Result.success();
    }

    /**
     * 描述：根据ID查询
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Integer id) {
        ImGroup imGroup = imGroupService.findById(id);
        return Result.success(imGroup);
    }

    /**
     * 描述：查询所有
     */
    @GetMapping
    public Result all() {
        return Result.success(imGroupService.findAll());
    }

    /**
     * 描述：分页查询
     */
    @PostMapping("/page")
    public Result page(@RequestBody ImGroup search,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "5") Integer pageSize) {
        return Result.success(imGroupService.findPage(search, pageNum, pageSize));
    }

    @GetMapping("/room/{roomId}/page")
    public Result roomPage(@PathVariable Integer roomId,
                           @RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.success(imGroupService.findPageByRoom(roomId, pageNum, pageSize));
    }

    @GetMapping("/unreadCount/{userId}")
    public Result getUnreadCount(@PathVariable Integer userId) {
        return Result.success(imGroupService.getUnreadCount(userId));
    }

    @GetMapping("/unreadCounts/{userId}")
    public Result getUnreadCounts(@PathVariable Integer userId) {
        return Result.success(imGroupService.getUnreadCounts(userId));
    }

    @PostMapping("/updateRead/{userId}")
    public Result updateRead(@PathVariable Integer userId) {
        imGroupService.updateRead(userId);
        return Result.success();
    }

    @PostMapping("/updateRead/{roomId}/{userId}")
    public Result updateRead(@PathVariable Integer roomId, @PathVariable Integer userId) {
        imGroupService.updateRead(roomId, userId);
        return Result.success();
    }

    @GetMapping("/room/{roomId}")
    public Result byRoom(@PathVariable Integer roomId) {
        com.example.entity.User user = com.example.common.JwtTokenUtils.getCurrentUser();
        if (user == null) {
            return Result.error("未登录");
        }
        if (!imRoomUserService.isMember(roomId, user.getId())) {
            return Result.error("您不是该房间成员，无法查看消息");
        }
        return Result.success(imGroupService.findByRoomId(roomId));
    }


}
