package com.schedulo.modules.auth.services;

import com.schedulo.modules.auth.dtos.requests.LoginRequest;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;

public interface AuthenticationService {

    RegisterUserResponse register(RegisterUserRequest userRequest);

    LoginResponse login(LoginRequest request);
}
