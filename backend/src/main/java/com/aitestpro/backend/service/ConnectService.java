package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.ConnectGroup;
import com.aitestpro.backend.domain.ConnectGroupMember;
import com.aitestpro.backend.domain.ConnectMessage;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.dto.connect.ConnectGroupRequest;
import com.aitestpro.backend.dto.connect.ConnectGroupResponse;
import com.aitestpro.backend.dto.connect.ConnectMessageRequest;
import com.aitestpro.backend.dto.connect.ConnectMessageResponse;
import com.aitestpro.backend.repository.ConnectGroupMemberRepository;
import com.aitestpro.backend.repository.ConnectGroupRepository;
import com.aitestpro.backend.repository.ConnectMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConnectService {

    private final ProjectAccessService projectAccessService;
    private final ConnectGroupRepository groupRepository;
    private final ConnectGroupMemberRepository memberRepository;
    private final ConnectMessageRepository messageRepository;

    public ConnectService(
            ProjectAccessService projectAccessService,
            ConnectGroupRepository groupRepository,
            ConnectGroupMemberRepository memberRepository,
            ConnectMessageRepository messageRepository
    ) {
        this.projectAccessService = projectAccessService;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional
    public List<ConnectGroupResponse> listGroups() {
        User user = projectAccessService.requireCurrentUser();
        ensureDefaultGroup(user);
        return groupRepository.findGroupsForUser(user.getId()).stream()
                .map(g -> new ConnectGroupResponse(g.getId(), g.getName(), g.getDescription()))
                .toList();
    }

    @Transactional
    public ConnectGroupResponse createGroup(ConnectGroupRequest request) {
        User user = projectAccessService.requireCurrentUser();
        String name = request.getName() == null ? "" : request.getName().trim();
        if (name.isBlank()) {
            throw new BusinessException("Group name is required.");
        }
        ConnectGroup group = groupRepository.save(new ConnectGroup(
                name,
                request.getDescription() == null ? null : request.getDescription().trim(),
                user
        ));
        memberRepository.save(new ConnectGroupMember(group, user));
        return new ConnectGroupResponse(group.getId(), group.getName(), group.getDescription());
    }

    @Transactional(readOnly = true)
    public List<ConnectMessageResponse> listMessages(long groupId) {
        User user = projectAccessService.requireCurrentUser();
        requireMembership(groupId, user.getId());
        return messageRepository.findByGroupIdOrderByCreatedAtAsc(groupId).stream()
                .map(m -> new ConnectMessageResponse(
                        m.getId(),
                        groupId,
                        m.getBody(),
                        displayName(m.getSender()),
                        m.getSender().getId(),
                        m.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public ConnectMessageResponse postMessage(long groupId, ConnectMessageRequest request) {
        User user = projectAccessService.requireCurrentUser();
        ConnectGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found."));
        requireMembership(groupId, user.getId());
        String body = request.getBody() == null ? "" : request.getBody().trim();
        if (body.isBlank()) {
            throw new BusinessException("Message cannot be empty.");
        }
        ConnectMessage saved = messageRepository.save(new ConnectMessage(group, user, body));
        return new ConnectMessageResponse(
                saved.getId(),
                groupId,
                saved.getBody(),
                displayName(user),
                user.getId(),
                saved.getCreatedAt()
        );
    }

    private void ensureDefaultGroup(User user) {
        List<ConnectGroup> existing = groupRepository.findGroupsForUser(user.getId());
        if (!existing.isEmpty()) {
            return;
        }
        ConnectGroup group = groupRepository.save(new ConnectGroup(
                "My Team",
                "Default group chat for your connected team.",
                user
        ));
        memberRepository.save(new ConnectGroupMember(group, user));
    }

    private void requireMembership(long groupId, long userId) {
        if (!memberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new BusinessException("You are not a member of this group.");
        }
    }

    private static String displayName(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }
}
