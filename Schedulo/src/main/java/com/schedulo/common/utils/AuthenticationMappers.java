package com.schedulo.common.utils;

import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;

import java.time.LocalDateTime;

public class AuthenticationMappers {

    public static User  mapRegister(RegisterUserRequest userRequest){
        User newUser = new User();
        newUser.setFullName(userRequest.getFullName());
        newUser.setEmail(userRequest.getEmail());
        newUser.setPhoneNumber(userRequest.getPhoneNumber());
        newUser.setPassword(userRequest.getPassword());
        newUser.setCreatedAt(LocalDateTime.now());
        return newUser;
    }

    // ADDED: registration mapping used by AuthenticationServiceImpl so the service does not
    // build the User entity itself. The caller passes the normalized email and the encoded password.
    public static User mapRegister(RegisterUserRequest userRequest, String normalizedEmail, String encodedPassword) {
        User newUser = new User();
        newUser.setFullName(userRequest.getFullName());
        newUser.setEmail(normalizedEmail);
        newUser.setPhoneNumber(userRequest.getPhoneNumber());
        newUser.setPassword(encodedPassword);
        newUser.setCreatedAt(LocalDateTime.now());
        return newUser;
    }

    public static RegisterUserResponse mapNew(User user){
        RegisterUserResponse userResponse = new RegisterUserResponse();
        userResponse.setFullName(user.getFullName());
        userResponse.setUserId(user.getId());
        return userResponse;
    }

    // ADDED: login response mapping moved out of AuthenticationServiceImpl.
    public static LoginResponse mapLogin(User user) {
        LoginResponse loginResponse = new LoginResponse();
        loginResponse.setFullName(user.getFullName());
        loginResponse.setStatus(true);
        loginResponse.setUserId(user.getId());
        return loginResponse;
    }
}
