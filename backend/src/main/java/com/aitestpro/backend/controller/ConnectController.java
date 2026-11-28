package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.connect.ConnectGroupRequest;
import com.aitestpro.backend.dto.connect.ConnectGroupResponse;
import com.aitestpro.backend.dto.connect.ConnectMessageRequest;
import com.aitestpro.backend.dto.connect.ConnectMessageResponse;
import com.aitestpro.backend.service.ConnectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/connect")
public class ConnectController {

    private final ConnectService connectService;

    public ConnectController(ConnectService connectService) {
        this.connectService = connectService;
    }

    @GetMapping("/groups")
    public List<ConnectGroupResponse> groups() {
        return connectService.listGroups();
    }

    @PostMapping("/groups")
    public ResponseEntity<ConnectGroupResponse> createGroup(@Valid @RequestBody ConnectGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(connectService.createGroup(request));
    }

    @GetMapping("/groups/{groupId}/messages")
    public List<ConnectMessageResponse> messages(@PathVariable long groupId) {
        return connectService.listMessages(groupId);
    }

    @PostMapping("/groups/{groupId}/messages")
    public ConnectMessageResponse postMessage(
            @PathVariable long groupId,
            @Valid @RequestBody ConnectMessageRequest request
    ) {
        return connectService.postMessage(groupId, request);
    }
}
