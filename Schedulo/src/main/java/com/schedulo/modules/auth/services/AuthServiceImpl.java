package com.schedulo.modules.auth.services;

import com.schedulo.modules.auth.dtos.requests.LoginRequest;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService{


    @Override
    public RegisterUserResponse register(RegisterUserRequest userRequest) {
        return null;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        return null;
    }
}
