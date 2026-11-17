package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.common.exceptions.ProviderAlreadyExistsException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import com.schedulo.modules.auth.services.AuthenticationService;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.ServiceItem;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ProviderServiceImplTest {
    @Autowired
    ProviderService providerService;

    @Autowired
    AuthenticationService authenticationService;

    @Autowired
    ProviderRepository providerRepository;

    @Autowired
    UserRepository userRepository;

    private String userId;

    @BeforeEach
    void setUp() {
        // Clear both collections so each assertion observes only data created by this test.
        providerRepository.deleteAll();
        userRepository.deleteAll();

        RegisterUserRequest userRequest = new RegisterUserRequest();
        userRequest.setFullName("Provider Test User");
        userRequest.setEmail("provider-test-@example.com");
        userRequest.setPassword("test-password");
        RegisterUserResponse registeredUser = authenticationService.register(userRequest);
        userId = registeredUser.getUserId();
    }

    @Test
    void registerService_mapsRequestPersistsProviderAndReturnsResponse() {
        RegisterServiceRequest request = validRequest(userId);

        RegisterServiceResponse response = providerService.registerService(request);

        assertEquals(1, providerRepository.count());
        Provider saved = providerRepository.findByUserId(userId).get();

        assertEquals(userId, saved.getUserId());
        assertEquals("Lagos Wellness", saved.getBusinessName());
        assertEquals("Africa/Lagos", saved.getTimeZone());
        assertEquals("lagos-wellness", saved.getSlug());
        ServiceItem service = saved.getService();
        assertNotNull(service);
        assertEquals("Consultation", service.getServiceName());
        assertEquals(45, service.getDurationInMinutes());
        assertEquals(new BigDecimal("12500.00"), service.getPrice());
        assertTrue(service.isActive());
        assertEquals(userId, response.getUserId());
        assertEquals(saved.getSlug(), response.getSlug());
    }

    @Test
    void registerService_rejectsUnknownUserWithoutSavingProvider() {
        RegisterServiceRequest request = validRequest("unknown-user-id");

        // Invalid accounts must fail before persistence is attempted.
        assertThrows(InvalidUserException.class, () -> providerService.registerService(request));
        assertEquals(0, providerRepository.count());
    }

    @Test
    void registerService_registerNewUser(){
        providerService.registerService(validRequest(userId));
        assertEquals(1, providerRepository.count());
    }

    @Test
    void registerService_rejectsSecondProviderForSameUser() {
        providerService.registerService(validRequest(userId));

        assertThrows(ProviderAlreadyExistsException.class,
                () -> providerService.registerService(validRequest(userId)));
        assertEquals(1, providerRepository.count());
    }

    @Test
    void registerService_addsSuffixWhenBusinessSlugIsAlreadyTaken() {
        RegisterServiceRequest first = validRequest(userId);
        providerService.registerService(first);

        RegisterUserRequest anotherUserRequest = new RegisterUserRequest();
        anotherUserRequest.setFullName("Another Provider");
        anotherUserRequest.setEmail("another-provider-" + System.nanoTime() + "@example.com");
        anotherUserRequest.setPassword("test-password");
        String anotherUserId = authenticationService.register(anotherUserRequest).getUserId();

        RegisterServiceResponse secondResponse = providerService.registerService(validRequest(anotherUserId));

        // Slug collision handling must produce a unique slug and return the stored value.
        assertEquals("lagos-wellness-2", secondResponse.getSlug());
        assertTrue(providerRepository.existsBySlug(secondResponse.getSlug()));
    }

    private RegisterServiceRequest validRequest(String requestUserId) {
        // Shared complete input ensures validation annotations and mapper-required values are populated.
        RegisterServiceRequest request = new RegisterServiceRequest();
        request.setUserId(requestUserId);
        request.setBusinessName("Lagos Wellness");
        request.setTimeZone("Africa/Lagos");
        request.setServiceName("Consultation");
        request.setDurationInMinutes(45);
        request.setPrice(new BigDecimal("12500.00"));
        return request;
    }
}
