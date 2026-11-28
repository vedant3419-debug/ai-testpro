package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.preference.UpdatePreferenceRequest;
import com.aitestpro.backend.dto.preference.UserPreferenceResponse;
import com.aitestpro.backend.service.UserPreferenceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/preferences")
public class UserPreferenceController {

    private final UserPreferenceService userPreferenceService;

    public UserPreferenceController(UserPreferenceService userPreferenceService) {
        this.userPreferenceService = userPreferenceService;
    }

    @GetMapping
    public UserPreferenceResponse get() {
        return userPreferenceService.getMine();
    }

    @PutMapping
    public UserPreferenceResponse update(@Valid @RequestBody UpdatePreferenceRequest request) {
        return userPreferenceService.updateMine(request);
    }
}
