package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "connect_messages")
public class ConnectMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ConnectGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_user_id", nullable = false)
    private User sender;

    @Column(nullable = false, length = 2000)
    private String body;

    protected ConnectMessage() {
    }

    public ConnectMessage(ConnectGroup group, User sender, String body) {
        this.group = group;
        this.sender = sender;
        this.body = body;
    }

    public ConnectGroup getGroup() {
        return group;
    }

    public User getSender() {
        return sender;
    }

    public String getBody() {
        return body;
    }
}
