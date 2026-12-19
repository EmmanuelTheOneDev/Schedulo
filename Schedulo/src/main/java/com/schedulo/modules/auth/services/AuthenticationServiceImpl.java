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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.schedulo.common.utils.AuthenticationMappers.mapNew;
import static com.schedulo.common.utils.AuthenticationMappers.mapRegister;

@Service
public class AuthenticationServiceImpl implements AuthenticationService{
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;


    @Override
    public RegisterUserResponse register(RegisterUserRequest userRequest) {
        // ADDED: normalize the email so "User@Mail.com " and "user@mail.com" are the same account.
        String email = userRequest.getEmail().trim().toLowerCase();
        Optional<User> userOptional = userRepository.findByEmail(email);
        if(userOptional.isPresent()) throw new ExistingUserException("Email already exist");

        User newUser = new User();
        newUser.setFullName(userRequest.getFullName());
        newUser.setEmail(email);
        newUser.setPhoneNumber(userRequest.getPhoneNumber());
        newUser.setPassword(passwordEncoder.encode(userRequest.getPassword()));
        newUser.setCreatedAt(LocalDateTime.now());
        User savedUser = userRepository.save(newUser);

        return mapNew(savedUser);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // ADDED: same email normalization as registration, so login matches regardless of case/spaces.
        Optional<User> userOptional = userRepository.findByEmail(request.getEmail().trim().toLowerCase());
        LoginResponse loginResponse = new LoginResponse();

        if(userOptional.isEmpty()) throw new UserNotFoundException("User not found");

        User foundUser = userOptional.get();

        if(!passwordEncoder.matches(request.getPassword(), foundUser.getPassword())) throw new IncorrectPasswordException("Password Is Incorrect");

        loginResponse.setFullName(foundUser.getFullName());
        loginResponse.setStatus(true);
        // ADDED: include the user id so the frontend can use the provider endpoints after login.
        loginResponse.setUserId(foundUser.getId());
        return loginResponse;
    }
}
