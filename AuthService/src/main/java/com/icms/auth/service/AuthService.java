package com.icms.auth.service;

import com.icms.auth.dto.AuthResult;
import com.icms.auth.dto.CreateUserRequest;
import com.icms.auth.dto.CreateUserResponse;
import com.icms.auth.dto.LoginRequest;
import com.icms.auth.dto.RegisterRequest;
import com.icms.auth.dto.RegisterResponse;

public interface AuthService {

	RegisterResponse register(RegisterRequest request);
	
	AuthResult  login(LoginRequest request);
		
	CreateUserResponse createUser(CreateUserRequest request);

	AuthResult refresh(String refreshToken);
	
	void logout(String refreshToken);
}
