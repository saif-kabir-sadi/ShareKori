package com.sharekori.service;

import com.sharekori.dto.AuthResponse;
import com.sharekori.dto.LoginRequest;
import com.sharekori.dto.RegisterRequest;
import com.sharekori.dto.UserDto;

public interface AuthService {

	AuthResponse register(RegisterRequest request);

	AuthResponse login(LoginRequest request);

	UserDto getCurrentUser();
}
