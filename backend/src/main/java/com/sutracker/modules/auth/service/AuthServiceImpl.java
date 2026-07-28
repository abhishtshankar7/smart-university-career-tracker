package com.sutracker.modules.auth.service;

import com.sutracker.modules.auth.dto.AuthResponse;
import com.sutracker.modules.auth.dto.LoginRequest;
import com.sutracker.modules.auth.dto.RegisterRequest;
import com.sutracker.modules.auth.exception.EmailAlreadyExistsException;
import com.sutracker.modules.user.entity.User;
import com.sutracker.modules.user.repository.UserRepository;
import com.sutracker.security.JwtService;
import com.sutracker.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .build();
        userRepository.save(user);

        return buildAuthResponse(new UserPrincipal(user));
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        return buildAuthResponse((UserPrincipal) authentication.getPrincipal());
    }

    private AuthResponse buildAuthResponse(UserPrincipal principal) {
        String accessToken = jwtService.generateAccessToken(principal);
        return new AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpirationMs(),
                principal.getId(),
                principal.getUsername(),
                principal.getFullName());
    }
}
