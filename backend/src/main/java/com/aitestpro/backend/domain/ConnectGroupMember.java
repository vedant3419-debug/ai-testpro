package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "connect_group_members")
public class ConnectGroupMember extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ConnectGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt = Instant.now();

    protected ConnectGroupMember() {
    }

    public ConnectGroupMember(ConnectGroup group, User user) {
        this.group = group;
        this.user = user;
        this.joinedAt = Instant.now();
    }

    public ConnectGroup getGroup() {
        return group;
    }

    public User getUser() {
        return user;
    }
}
