package com.schedulo.common.utils;

import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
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

    public static RegisterUserResponse mapNew(User user){
        RegisterUserResponse userResponse = new RegisterUserResponse();
        userResponse.setFullName(user.getFullName());
        userResponse.setUserId(user.getId());
        return userResponse;
    }
}
