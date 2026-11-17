package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import com.schedulo.modules.auth.services.AuthenticationService;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ProviderServiceImplTest {
    private String fullName = "fullName";
    private String email =  "email@gmail.com";
    private String password =  "password";
    private RegisterUserRequest registerUserRequest;
    private RegisterUserResponse response;
    private RegisterServiceRequest registerServiceRequest;
    private String userId;

    @Autowired
    ProviderService providerService;

    @Autowired
    AuthenticationService authenticationService;

    @Autowired
    ProviderRepository providerRepository;

    @Autowired
    UserRepository userRepository;


    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        providerRepository.deleteAll();
        registerUserRequest = new RegisterUserRequest();
        registerUserRequest.setFullName(fullName);
        registerUserRequest.setEmail(email);
        registerUserRequest.setPassword(password);
        response = authenticationService.register(registerUserRequest);
        userId = response.getUserId();
    }

    @Test
    public void testThatUserCanRegisterService_ServiceIsStored(){
        assertEquals(0, providerRepository.count());
        registerServiceRequest = new RegisterServiceRequest();
        registerServiceRequest.setUserId(userId);
        providerService.registerService(registerServiceRequest);
        assertEquals(1, providerRepository.count());
    }


    @Test
    public void testThatWhenInvalidUserRegisterService_ErrorIsThrown(){
        assertEquals(0, providerRepository.count());
        registerServiceRequest = new RegisterServiceRequest();
        registerServiceRequest.setUserId("unknown-user-id");
        assertThrows(InvalidUserException.class, ()-> providerService.registerService(registerServiceRequest));
    }

}
