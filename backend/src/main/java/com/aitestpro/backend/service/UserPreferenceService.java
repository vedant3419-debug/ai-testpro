package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.UserPreference;
import com.aitestpro.backend.domain.enums.ThemePreference;
import com.aitestpro.backend.dto.preference.UpdatePreferenceRequest;
import com.aitestpro.backend.dto.preference.UserPreferenceResponse;
import com.aitestpro.backend.repository.UserPreferenceRepository;
import com.aitestpro.backend.repository.UserRepository;
import com.aitestpro.backend.security.AuthSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserPreferenceService {

    private final UserPreferenceRepository userPreferenceRepository;
    private final UserRepository userRepository;

    public UserPreferenceService(
            UserPreferenceRepository userPreferenceRepository,
            UserRepository userRepository
    ) {
        this.userPreferenceRepository = userPreferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserPreferenceResponse getMine() {
        Long userId = AuthSupport.requireUserId();
        return userPreferenceRepository.findById(userId)
                .map(UserPreferenceResponse::from)
                .orElseGet(UserPreferenceResponse::defaults);
    }

    public UserPreferenceResponse updateMine(UpdatePreferenceRequest request) {
        Long userId = AuthSupport.requireUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Please sign in to continue."));
        UserPreference preference = userPreferenceRepository.findById(userId)
                .orElseGet(() -> new UserPreference(user));
        if (request.getTheme() != null) {
            preference.setTheme(request.getTheme());
        }
        if (request.getDefaultBrowser() != null) {
            String browser = request.getDefaultBrowser().trim();
            preference.setDefaultBrowser(browser.isEmpty() ? null : browser);
        }
        return UserPreferenceResponse.from(userPreferenceRepository.save(preference));
    }
}
