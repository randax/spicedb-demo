package com.gitty.api.security;

import com.gitty.api.entity.User;
import com.gitty.api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class OAuth2UserService extends DefaultOAuth2UserService {

    private static final Logger log = LoggerFactory.getLogger(OAuth2UserService.class);

    private final UserRepository userRepository;

    public OAuth2UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String zitadelId = String.valueOf(attributes.get("sub"));
        String username = (String) attributes.getOrDefault("preferred_username", zitadelId);
        String email = (String) attributes.getOrDefault("email", username + "@gitty.local");
        String displayName = (String) attributes.getOrDefault("name", username);
        String avatarUrl = (String) attributes.get("picture");

        log.info("OAuth2 login for user: zitadelId={}, username={}", zitadelId, username);

        User user = userRepository.findByZitadelId(zitadelId)
                .map(existingUser -> {
                    log.debug("Updating existing user: {}", existingUser.getUsername());
                    existingUser.setUsername(username);
                    existingUser.setEmail(email);
                    existingUser.setDisplayName(displayName);
                    existingUser.setAvatarUrl(avatarUrl);
                    return userRepository.save(existingUser);
                })
                .orElseGet(() -> {
                    log.info("Creating new user from Zitadel: username={}", username);
                    User newUser = User.builder()
                            .zitadelId(zitadelId)
                            .username(username)
                            .email(email)
                            .displayName(displayName)
                            .avatarUrl(avatarUrl)
                            .build();
                    return userRepository.save(newUser);
                });

        return new UserPrincipal(user, attributes);
    }
}
