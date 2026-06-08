package com.example.service;

import cn.hutool.core.lang.Dict;
import cn.hutool.core.date.DateUtil;
import cn.hutool.json.JSONUtil;
import com.example.common.WebSocketSingleServer;
import com.example.dao.ImSingleDao;
import com.example.entity.ImSingle;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;

import tk.mybatis.mapper.entity.Example;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Arrays;

@Service
public class ImSingleService {

    @Resource
    private ImSingleDao imSingleDao;

    public ImSingle add(ImSingle imSingle) {
        imSingleDao.insertSelective(imSingle);
        // Debug log the inserted imSingle record
        try {
            org.slf4j.LoggerFactory.getLogger(ImSingleService.class).info("ImSingle add: id={}, from={}, to={}, type={}", imSingle.getId(), imSingle.getFromuser(), imSingle.getTouser(), imSingle.getType());
        } catch (Exception e) {
            // ignore
        }
        return imSingle;
    }

    public List<ImSingle> findNotifications(String toUser) {
        Example example = new Example(ImSingle.class);
        example.createCriteria().andEqualTo("touser", toUser)
               .andIn("type", Arrays.asList("apply_join", "apply_friend", "agree_friend", "agree_join"));
        example.setOrderByClause("time desc");
        return imSingleDao.selectByExample(example);
    }

    public List<ImSingle> findByUsername(String fromUser, String toUser) {
        List<ImSingle> list = imSingleDao.findByUsername(fromUser, toUser);
        // Double check filtering in service layer
        list = list.stream().filter(msg -> 
            !"apply_friend".equals(msg.getType()) && 
            !"agree_friend".equals(msg.getType()) && 
            !"apply_join".equals(msg.getType()) && 
            !"agree_join".equals(msg.getType())
        ).collect(Collectors.toList());

        list.forEach(x -> {
            if (x.getTouser().equals(fromUser) && x.getFromuser().equals(toUser)) {
                x.setReaded(1);
                imSingleDao.updateByPrimaryKey(x);
            }
        });
        return list;
    }

    public Dict findUnReadNums(String toUsername) {
        List<ImSingle> list = imSingleDao.findByToUsername(toUsername);
        // Double check filtering in service layer
        list = list.stream().filter(msg -> 
            !"apply_friend".equals(msg.getType()) && 
            !"agree_friend".equals(msg.getType()) && 
            !"apply_join".equals(msg.getType()) && 
            !"agree_join".equals(msg.getType())
        ).collect(Collectors.toList());

        Map<String, List<ImSingle>> collect = list.stream().collect(Collectors.groupingBy(ImSingle::getFromuser));
        Dict dict = Dict.create();
        collect.forEach((k,v) -> dict.set(k, v.size()));
        return dict;
    }

    public void recall(Integer id) {
        ImSingle imSingle = imSingleDao.selectByPrimaryKey(id);
        if (imSingle == null) {
            throw new CustomException("消息不存在");
        }
        // 校验时间 2分钟
        String time = imSingle.getTime();
        try {
            Date msgDate = DateUtil.parse(time);
            long diff = System.currentTimeMillis() - msgDate.getTime();
            if (diff > 2 * 60 * 1000) {
                throw new CustomException("发送时间超过2分钟，无法撤回");
            }
        } catch (Exception e) {
            if (e instanceof CustomException) {
                throw e;
            }
            throw new CustomException("时间解析错误");
        }

        imSingle.setContent("消息已撤回");
        imSingle.setType("recall");
        imSingleDao.updateByPrimaryKeySelective(imSingle);

        // 发送websocket消息
        WebSocketSingleServer.sendAllMessage(JSONUtil.toJsonStr(imSingle));
    }

    public void delete(Integer id) {
        ImSingle imSingle = imSingleDao.selectByPrimaryKey(id);
        if (imSingle == null) {
            return;
        }
        imSingleDao.deleteByPrimaryKey(id);
        // 发送websocket消息通知前端删除
        imSingle.setType("delete");
        WebSocketSingleServer.sendAllMessage(JSONUtil.toJsonStr(imSingle));
    }

    public void markAsRead(Integer id) {
        if (id == null) return;
        ImSingle imSingle = new ImSingle();
        imSingle.setId(id);
        imSingle.setReaded(1);
        imSingleDao.updateByPrimaryKeySelective(imSingle);
    }
}