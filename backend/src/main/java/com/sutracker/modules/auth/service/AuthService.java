package com.sutracker.modules.auth.service;

import com.sutracker.modules.auth.dto.AuthResponse;
import com.sutracker.modules.auth.dto.LoginRequest;
import com.sutracker.modules.auth.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
