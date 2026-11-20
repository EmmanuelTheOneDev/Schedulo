package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
import com.schedulo.common.exceptions.ProviderAlreadyExistsException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import com.schedulo.modules.auth.services.AuthenticationService;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateServiceNameRequest;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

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
        providerRepository.deleteAll();
        userRepository.deleteAll();

        RegisterUserRequest userRequest = new RegisterUserRequest();
        userRequest.setFullName("Provider Test User");
        userRequest.setEmail("provider-test-@example.com");
        userRequest.setPassword("test-password");
        RegisterUserResponse registeredUser = authenticationService.register(userRequest);
        userId = registeredUser.getUserId();
    }
    private RegisterServiceRequest validRequest(String requestUserId) {

        RegisterServiceRequest request = new RegisterServiceRequest ();
        request.setUserId(requestUserId);
        request.setBusinessName("Lagos Wellness");
        request.setServiceName("Consultation");
        request.setDurationInMinutes(45);
        request.setPrice(new BigDecimal("12500.00"));
        request.setRangeStartMinute(540);
        request.setRangeEndMinute(1020);
        return request;
    }
    private List<DayRule> populateDayRules(int rangeStartMinute, int rangeEndMinute){
        List<DayRule> dayRules = new ArrayList<>();
        DaysOfTheWeek [] dayOfWeeks = DaysOfTheWeek.values();
        int counter = 0;

        for(int day = 0; day <7; day++){
            DayRule dayRule = new DayRule();
            dayRule.setDay(dayOfWeeks[counter]);
            dayRule.setOpen(true);
            dayRule.setRangeStartMinute(rangeStartMinute);
            dayRule.setRangeEndMinute(rangeEndMinute);
            dayRules.add(dayRule);
        }
        return dayRules;
    }

    @Test
    void registerService_savesProviderAndReturnsResponse() {
        RegisterServiceRequest request = validRequest(userId);

        RegisterServiceResponse response = providerService.registerService(request);

        assertEquals(1, providerRepository.count());
        Provider saved = providerRepository.findByUserId(userId).get();

        assertEquals(userId, saved.getUserId());
        assertEquals("Lagos Wellness", saved.getBusinessName());
        assertEquals("GMT+01:00", saved.getTimeZone());
        assertEquals("lagos-wellness", saved.getSlug());
        assertEquals(new BigDecimal("12500.00"), saved.getPricePerChunk());
        assertEquals(new TimeChunk(request.getDurationInMinutes()), saved.getTimeChunk());
        assertEquals("Consultation", saved.getServiceName());
        List<DayRule> weekRules = populateDayRules(request.getRangeStartMinute(), request.getRangeEndMinute());

        assertEquals(weekRules, saved.getWeekRules());

        assertEquals(userId, response.getUserId());
        assertEquals(saved.getSlug(), response.getSlug());
    }

    @Test
    void registerService_rejectsUnknownUserWithoutSavingProvider_errorIsThrown() {
        RegisterServiceRequest request = new RegisterServiceRequest();
        request.setUserId("Invalid-Id");

        assertThrows(InvalidUserException.class, ()-> providerService.registerService(request));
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
        RegisterServiceRequest firstRequest = validRequest(userId);
        providerService.registerService(firstRequest);

        RegisterUserRequest secondUserRequest = new RegisterUserRequest();
        secondUserRequest.setFullName("Second Provider Test User");
        secondUserRequest.setEmail("provider-test-second@example.com");
        secondUserRequest.setPassword("test-password");
        String secondUserId = authenticationService.register(secondUserRequest).getUserId();

        RegisterServiceRequest secondRequest = validRequest(secondUserId);
        RegisterServiceResponse response = providerService.registerService(secondRequest);

        assertEquals(2, providerRepository.count());
        assertEquals("lagos-wellness-2", response.getSlug());
        assertEquals("lagos-wellness-2", providerRepository.findByUserId(secondUserId)
                .orElseThrow().getSlug());
    }

    @Test
    void registerService_populatesDayRulesWithRequestedRange() {
        int expectedStartMinute = 615;
        int expectedEndMinute = 1095;
        RegisterServiceRequest request = validRequest(userId);
        request.setRangeStartMinute(expectedStartMinute);
        request.setRangeEndMinute(expectedEndMinute);

        providerService.registerService(request);

        Provider saved = providerRepository.findByUserId(userId).orElseThrow();
        assertEquals(7, saved.getWeekRules().size());
        assertFalse(saved.getWeekRules().isEmpty());
        assertTrue(saved.getWeekRules().stream().allMatch(rule ->
                rule.getRangeStartMinute() == expectedStartMinute
                        && rule.getRangeEndMinute() == expectedEndMinute));
    }

    @Test
    void registerService_canChangeBusinessNameAndSlug(){
        RegisterServiceRequest registerRequest = validRequest(userId);
        providerService.registerService(registerRequest);

        UpdateBusinessNameRequest updatedRequest = new UpdateBusinessNameRequest();
        updatedRequest.setBusinessName("Bolatito Skincare");
        updatedRequest.setUserId(userId);

        UpdateBusinessNameResponse response = providerService.updateBusinessName(updatedRequest);
        Provider provider = providerRepository.findByUserId(userId).orElseThrow();

        assertEquals("Bolatito Skincare", provider.getBusinessName());
        assertEquals("bolatito-skincare", response.getUpdatedSlug());
    }

    @Test
    void registerService_withoutRegisteredProviderThrowsException(){
        UpdateBusinessNameRequest request = new UpdateBusinessNameRequest();
        request.setUserId(userId);
        request.setBusinessName("Updated Business");

        assertThrows(ProviderDoesNotExistException.class, () -> providerService.updateBusinessName(request));
        assertEquals(0, providerRepository.count());
    }

    @Test
    void registerService_canChangeServiceName(){
        RegisterServiceRequest registerRequest = validRequest(userId);
        providerService.registerService(registerRequest);

        UpdateServiceNameRequest request = new UpdateServiceNameRequest();
        request.setUserId(userId);
        request.setServiceName("Updated Service");

        UpdateServiceNameResponse response = new UpdateServiceNameResponse();



    }

    @Test
    void registerService_canChangePricePerChunk(){}

    @Test
    void registerService_canChangeTimeChunk(){}

    @Test
    void registerService_canChangeWorkingTime(){}
}
