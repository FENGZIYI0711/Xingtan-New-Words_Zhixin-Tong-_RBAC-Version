package com.example.entity;

import javax.persistence.*;
import tk.mybatis.mapper.annotation.KeySql;

@Table(name = "im_room_user")
public class ImRoomUser {
    @Id
    @KeySql(useGeneratedKeys = true)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "room_id")
    private Integer roomId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "joined_at")
    private String joinedAt;

    @Column(name = "last_read_msg_id")
    private Integer lastReadMsgId;

    public Integer getLastReadMsgId() {
        return lastReadMsgId;
    }

    public void setLastReadMsgId(Integer lastReadMsgId) {
        this.lastReadMsgId = lastReadMsgId;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getRoomId() {
        return roomId;
    }

    public void setRoomId(Integer roomId) {
        this.roomId = roomId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(String joinedAt) {
        this.joinedAt = joinedAt;
    }
}
