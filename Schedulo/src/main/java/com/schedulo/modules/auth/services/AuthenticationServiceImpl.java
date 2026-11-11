package com.schedulo.modules.auth.services;

import com.schedulo.common.exceptions.ExistingUserException;
import com.schedulo.common.exceptions.IncorrectPasswordException;
import com.schedulo.common.exceptions.UserNotFoundException;
import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.auth.dtos.requests.LoginRequest;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.schedulo.common.utils.AuthenticationMappers.mapNew;
import static com.schedulo.common.utils.AuthenticationMappers.mapRegister;

@Service
public class AuthenticationServiceImpl implements AuthenticationService{
    @Autowired
    private UserRepository userRepository;


    @Override
    public RegisterUserResponse register(RegisterUserRequest userRequest) {
        Optional<User> userOptional = userRepository.findByEmail(userRequest.getEmail());
        if(userOptional.isPresent()) throw new ExistingUserException("Email already exist");

        User newUser = mapRegister(userRequest);

        User savedUser = userRepository.save(newUser);

        return mapNew(savedUser);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        Optional<User> userOptional = userRepository.findByEmail(request.getEmail());
        LoginResponse loginResponse = new LoginResponse();

        if(userOptional.isEmpty()) throw new UserNotFoundException("User not found");

        User foundUser = userOptional.get();

        if(!foundUser.getPassword().equals(request.getPassword())) throw new IncorrectPasswordException("Password Is Incorrect");

        loginResponse.setFullName(foundUser.getFullName());
        loginResponse.setStatus(true);
        return loginResponse;
    }
}
