package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.ConnectGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConnectGroupRepository extends JpaRepository<ConnectGroup, Long> {

    @Query("""
            select distinct g from ConnectGroup g
            join ConnectGroupMember m on m.group = g
            where m.user.id = :userId
            order by g.name asc
            """)
    List<ConnectGroup> findGroupsForUser(@Param("userId") Long userId);
}
