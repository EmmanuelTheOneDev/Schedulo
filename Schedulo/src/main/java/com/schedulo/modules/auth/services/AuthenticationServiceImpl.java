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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.schedulo.common.utils.AuthenticationMappers.mapLogin;
import static com.schedulo.common.utils.AuthenticationMappers.mapNew;
import static com.schedulo.common.utils.AuthenticationMappers.mapRegister;

@Service
public class AuthenticationServiceImpl implements AuthenticationService{
    // CHANGED: constructor injection with final fields (testable, no field reflection).
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthenticationServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public RegisterUserResponse register(RegisterUserRequest userRequest) {
        // Normalize the email so "User@Mail.com " and "user@mail.com" are the same account.
        String email = userRequest.getEmail().trim().toLowerCase();
        Optional<User> userOptional = userRepository.findByEmail(email);
        if(userOptional.isPresent()) throw new ExistingUserException("Email already exist");

        // CHANGED: entity construction moved to AuthenticationMappers.
        User newUser = mapRegister(userRequest, email, passwordEncoder.encode(userRequest.getPassword()));
        User savedUser = userRepository.save(newUser);

        return mapNew(savedUser);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        Optional<User> userOptional = userRepository.findByEmail(request.getEmail().trim().toLowerCase());

        if(userOptional.isEmpty()) throw new UserNotFoundException("User not found");

        User foundUser = userOptional.get();

        if(!passwordEncoder.matches(request.getPassword(), foundUser.getPassword())) throw new IncorrectPasswordException("Password Is Incorrect");

        // CHANGED: response construction moved to AuthenticationMappers (includes userId).
        return mapLogin(foundUser);
    }
}
