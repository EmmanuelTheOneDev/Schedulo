package com.schedulo.common.utils;

import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for AuthenticationMappers - pure mapping, no Spring context. */
class AuthenticationMappersTest {

    private RegisterUserRequest registerRequest() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setFullName("Jordan Lee");
        request.setEmail("Jordan@Example.com");
        request.setPhoneNumber("+2348012345678");
        request.setPassword("raw-password");
        return request;
    }

    @Test
    void mapRegister_copiesAllRequestFieldsAndSetsCreatedAt() {
        User user = AuthenticationMappers.mapRegister(registerRequest());

        assertEquals("Jordan Lee", user.getFullName());
        assertEquals("Jordan@Example.com", user.getEmail());
        assertEquals("+2348012345678", user.getPhoneNumber());
        assertEquals("raw-password", user.getPassword());
        assertNotNull(user.getCreatedAt());
        assertEquals(null, user.getId());
    }

    @Test
    void mapRegisterWithNormalizedEmailAndEncodedPassword_usesProvidedValues() {
        User user = AuthenticationMappers.mapRegister(registerRequest(), "jordan@example.com", "bcrypt-hash");

        assertEquals("jordan@example.com", user.getEmail());
        assertEquals("bcrypt-hash", user.getPassword());
        assertEquals("Jordan Lee", user.getFullName());
        assertEquals("+2348012345678", user.getPhoneNumber());
        assertNotNull(user.getCreatedAt());
    }

    @Test
    void mapNew_returnsUserIdAndFullName() {
        User user = new User();
        user.setId("user-1");
        user.setFullName("Jordan Lee");

        RegisterUserResponse response = AuthenticationMappers.mapNew(user);

        assertEquals("user-1", response.getUserId());
        assertEquals("Jordan Lee", response.getFullName());
    }

    @Test
    void mapLogin_returnsFullNameUserIdAndSuccessStatus() {
        User user = new User();
        user.setId("user-1");
        user.setFullName("Jordan Lee");

        LoginResponse response = AuthenticationMappers.mapLogin(user);

        assertEquals("Jordan Lee", response.getFullName());
        assertEquals("user-1", response.getUserId());
        assertTrue(response.isStatus());
    }
}
