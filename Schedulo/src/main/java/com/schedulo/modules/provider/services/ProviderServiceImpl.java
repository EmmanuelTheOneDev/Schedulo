package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.common.exceptions.ProviderAlreadyExistsException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.schedulo.common.utils.ProviderMappers.mapProvider;
import static com.schedulo.common.utils.ProviderMappers.mapRegister;

@Service
public class ProviderServiceImpl implements ProviderService {
    private ProviderRepository providerRepository;
    private UserRepository userRepository;

    public ProviderServiceImpl(@Autowired ProviderRepository providerRepository, @Autowired UserRepository userRepository) {
        this.providerRepository = providerRepository;
        this.userRepository = userRepository;
    }

    @Override
    public RegisterServiceResponse registerService(RegisterServiceRequest request) {
        validateId(request.getUserId());
        validateNewProvider(request.getUserId());

        Provider newProvider = mapRegister(request);

        newProvider.setTimeZone(setSystemTimeZone());
        newProvider.setSlug(generateUniqueSlug(request.getBusinessName()));
        newProvider.setWeekRules(populateDayRules(request.getRangeStartMinute(), request.getRangeEndMinute()));

        Provider saved = providerRepository.save(newProvider);

        return mapProvider(saved);
    }

    @Override
    public UpdateBusinessNameResponse updateBusinessName(UpdateBusinessNameRequest request) {
        validateId(request.getUserId());
        validateProvider(request.getUserId());

        Provider foundProvider = providerRepository.findByUserId(request.getUserId()).get();

        foundProvider.setBusinessName(request.getBusinessName());
        foundProvider.setSlug(generateUniqueSlug(request.getBusinessName()));

        Provider updateProvider = providerRepository.save(foundProvider);

        UpdateBusinessNameResponse response = new UpdateBusinessNameResponse();
        response.setUpdatedSlug(updateProvider.getSlug());

        return response;
    }

    private void validateProvider(String userId) {
        if(providerRepository.findByUserId(userId).isEmpty()) throw new ProviderDoesNotExistException("Provider with userId " + userId + " does not exist");
    }

    private String generateUniqueSlug(String businessName) {
        String base = businessName.toLowerCase().replaceAll("[^a-z0-9]+", "-");

        String slug = base;
        int counter = 2;
        while (providerRepository.existsBySlug(slug)) {
            slug = base + "-" + counter++;
        }
        return slug;
    }

    private void validateId(String userId){
        userRepository.findById(userId)
                .orElseThrow(() -> new InvalidUserException("Invalid User"));
    }

    private void validateNewProvider(String userId){
        if (providerRepository.existsByUserId(userId))
            throw new ProviderAlreadyExistsException("User already has a provider profile");
    }



    private String setSystemTimeZone(){
        return ZonedDateTime.now()
                .format(DateTimeFormatter.ofPattern("OOOO", Locale.ENGLISH));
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
}
