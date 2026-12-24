package com.schedulo.modules.auth.services;

import com.schedulo.common.exceptions.ExistingUserException;
import com.schedulo.common.exceptions.IncorrectPasswordException;
import com.schedulo.common.exceptions.UserNotFoundException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.auth.dtos.requests.LoginRequest;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class AuthServiceImplTest {
    private String fullName = "Segun Swims";
    private String email = "Shege@gmail.com";
    private String phoneNumber = "+2348012345678";
    private String password = "qwertyuiop";
    private RegisterUserRequest userRequest;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthenticationService authenticationService;

    @BeforeEach
    public void setup(){
        userRepository.deleteAll();
        userRequest = new RegisterUserRequest();
        userRequest.setFullName(fullName);
        userRequest.setEmail(email);
        userRequest.setPhoneNumber(phoneNumber);
        userRequest.setPassword(password);
    }

    @Test
    public void testThatWhenIRegisterUserCountIsOne(){
        assertEquals(0L, userRepository.count());
        authenticationService.register(userRequest);
        assertEquals(1L, userRepository.count());
    }

    @Test
    public void testThatWhenIRegisterUser_UserDetailsIsSaved(){
        RegisterUserResponse userResponse = authenticationService.register(userRequest);
        assertEquals(fullName, userResponse.getFullName());
        // ADDED: emails are normalized to lowercase on save, so look up the normalized value.
        assertEquals(phoneNumber, userRepository.findByEmail(email.toLowerCase()).orElseThrow().getPhoneNumber());
    }

    @Test
    public void testThatWhenIRegisterUser_IdIsSet(){
        RegisterUserResponse userResponse = authenticationService.register(userRequest);
        assertNotNull(userResponse.getUserId());
    }

    @Test
    public void testThatWhenIRegisterUserAndLogin_StatusIsTrue(){
        authenticationService.register(userRequest);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(email);
        loginRequest.setPassword(password);
        LoginResponse loginResponse = authenticationService.login(loginRequest);
        assertTrue(loginResponse.isStatus());
    }

    @Test
    public void testThatWhenILoginWithInvalidEmail_ErrorIsThrown(){
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(email);
        assertThrows(UserNotFoundException.class, ()-> authenticationService.login(loginRequest) );
    }

    @Test
    public void testThatWHenILoginWithValidEmailAndIncorrectPassword_ErrorIsThrown(){
        authenticationService.register(userRequest);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(email);
        loginRequest.setPassword("password");
        assertThrows(IncorrectPasswordException.class, ()-> authenticationService.login(loginRequest) );
    }

    @Test
    public void testThatWhenIRegisterWithExistingEmail_ErrorIsThrown(){
        authenticationService.register(userRequest);
        assertThrows(ExistingUserException.class, ()-> authenticationService.register(userRequest));
    }

    // ADDED: email is normalized (trimmed + lowercased) on registration.
    @Test
    public void testThatWhenIRegisterWithMixedCaseEmail_ItIsSavedNormalized(){
        userRequest.setEmail("  Mixed@Example.COM ");
        authenticationService.register(userRequest);

        assertTrue(userRepository.findByEmail("mixed@example.com").isPresent());
        assertTrue(userRepository.findByEmail("  Mixed@Example.COM ").isEmpty());
    }

    // ADDED: login returns the user id (used by the provider dashboard).
    @Test
    public void testThatWhenILogin_UserIdIsReturned(){
        RegisterUserResponse registered = authenticationService.register(userRequest);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(email);
        loginRequest.setPassword(password);

        LoginResponse loginResponse = authenticationService.login(loginRequest);

        assertEquals(registered.getUserId(), loginResponse.getUserId());
    }

    // ADDED: login is case-insensitive and trims spaces around the email.
    @Test
    public void testThatWhenILoginWithDifferentEmailCaseOrSpaces_StatusIsTrue(){
        authenticationService.register(userRequest);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("  shege@GMAIL.com ");
        loginRequest.setPassword(password);

        assertTrue(authenticationService.login(loginRequest).isStatus());
    }
}