package com.schedulo.modules.auth.controllers;

import com.schedulo.common.utils.ApiResponse;
import com.schedulo.modules.auth.dtos.requests.LoginRequest;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import com.schedulo.modules.auth.services.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService){
        this.authenticationService = authenticationService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse> register(@Valid @RequestBody RegisterUserRequest userRequest){
        RegisterUserResponse response = authenticationService.register(userRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body( new ApiResponse(true, response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(@Valid @RequestBody LoginRequest request){
        LoginResponse response = authenticationService.login(request);
        return ResponseEntity.status(HttpStatus.OK).body( new ApiResponse( true, response));
    }
}
