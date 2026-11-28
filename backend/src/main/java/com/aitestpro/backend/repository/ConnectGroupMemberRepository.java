package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.ConnectGroupMember;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectGroupMemberRepository extends JpaRepository<ConnectGroupMember, Long> {

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);
}
