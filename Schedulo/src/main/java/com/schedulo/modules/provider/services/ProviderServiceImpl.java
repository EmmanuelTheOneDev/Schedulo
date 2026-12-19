package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.common.exceptions.ProviderAlreadyExistsException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdatePricePerChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateServiceNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateTimeChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateWorkingTimeRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
// ADDED for the provider dashboard.
import com.schedulo.modules.provider.dtos.responses.ProviderDetailsResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdatePricePerChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateTimeChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateWorkingTimeResponse;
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
        newProvider.setSlug(generateUniqueSlug(request.getBusinessName(), null));
        newProvider.setWeekRules(populateDayRules(request.getRangeStartMinute(), request.getRangeEndMinute()));

        Provider saved = providerRepository.save(newProvider);

        return mapProvider(saved);
    }

    @Override
    public UpdateBusinessNameResponse updateBusinessName(UpdateBusinessNameRequest request) {
        validateId(request.getUserId());
        Provider foundProvider = getProvider(request.getUserId());

        foundProvider.setBusinessName(request.getBusinessName());
        foundProvider.setSlug(generateUniqueSlug(request.getBusinessName(), foundProvider.getSlug()));

        Provider updateProvider = providerRepository.save(foundProvider);

        UpdateBusinessNameResponse response = new UpdateBusinessNameResponse();
        response.setUpdatedSlug(updateProvider.getSlug());

        return response;
    }

    @Override
    public UpdateServiceNameResponse updateServiceName(UpdateServiceNameRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setServiceName(request.getServiceName());
        providerRepository.save(provider);

        UpdateServiceNameResponse response = new UpdateServiceNameResponse();
        response.setStatus(true);
        return response;
    }

    @Override
    public UpdatePricePerChunkResponse updatePricePerChunk(UpdatePricePerChunkRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setPricePerChunk(request.getPrice());
        providerRepository.save(provider);

        UpdatePricePerChunkResponse response = new UpdatePricePerChunkResponse();
        response.setStatus(true);
        return response;
    }

    @Override
    public UpdateTimeChunkResponse updateTimeChunk(UpdateTimeChunkRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setTimeChunk(new TimeChunk(request.getDurationInMinutes()));
        providerRepository.save(provider);

        UpdateTimeChunkResponse response = new UpdateTimeChunkResponse();
        response.setStatus(true);
        return response;
    }

    @Override
    public UpdateWorkingTimeResponse updateWorkingTime(UpdateWorkingTimeRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setWeekRules(populateDayRules(request.getRangeStartMinute(), request.getRangeEndMinute()));
        providerRepository.save(provider);

        UpdateWorkingTimeResponse response = new UpdateWorkingTimeResponse();
        response.setStatus(true);
        return response;
    }

    private Provider getProvider(String userId) {
        return providerRepository.findByUserId(userId)
                .orElseThrow(() -> new ProviderDoesNotExistException("Provider with userId " + userId + " does not exist"));
    }

    // ADDED for the provider dashboard: exposes the provider's current published settings.
    @Override
    public ProviderDetailsResponse getProviderDetails(String userId) {
        validateId(userId);
        Provider provider = getProvider(userId);

        ProviderDetailsResponse response = new ProviderDetailsResponse();
        response.setUserId(provider.getUserId());
        response.setBusinessName(provider.getBusinessName());
        response.setSlug(provider.getSlug());
        response.setServiceName(provider.getServiceName());
        response.setTimeZone(provider.getTimeZone());
        response.setChunkDuration(provider.getTimeChunk() == null ? 0 : provider.getTimeChunk().getChunkDuration());
        response.setPricePerChunk(provider.getPricePerChunk());
        response.setWeekRules(provider.getWeekRules());
        return response;
    }

    private String generateUniqueSlug(String businessName, String currentSlug) {
        String base = businessName.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");

        String slug = base;
        int counter = 2;
        while (providerRepository.existsBySlug(slug) && !slug.equals(currentSlug)) {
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
        for (DaysOfTheWeek dayOfWeek : DaysOfTheWeek.values()) {
            DayRule dayRule = new DayRule();
            dayRule.setDay(dayOfWeek);
            dayRule.setOpen(true);
            dayRule.setRangeStartMinute(rangeStartMinute);
            dayRule.setRangeEndMinute(rangeEndMinute);
            dayRules.add(dayRule);
        }
        return dayRules;
    }
}
