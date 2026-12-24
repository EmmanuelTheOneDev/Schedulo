package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.common.exceptions.ProviderAlreadyExistsException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdatePricePerChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateServiceNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateTimeChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateWorkingTimeRequest;
import com.schedulo.modules.provider.dtos.responses.ProviderDetailsResponse;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdatePricePerChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateTimeChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateWorkingTimeResponse;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import static com.schedulo.common.utils.ProviderMappers.mapDetails;
import static com.schedulo.common.utils.ProviderMappers.mapProvider;
import static com.schedulo.common.utils.ProviderMappers.mapRegister;
import static com.schedulo.common.utils.ProviderMappers.mapUpdatedBusinessName;
import static com.schedulo.common.utils.ProviderMappers.mapUpdatedPricePerChunk;
import static com.schedulo.common.utils.ProviderMappers.mapUpdatedServiceName;
import static com.schedulo.common.utils.ProviderMappers.mapUpdatedTimeChunk;
import static com.schedulo.common.utils.ProviderMappers.mapUpdatedWorkingTime;
import static com.schedulo.common.utils.ProviderMappers.mapWeekRules;

@Service
public class ProviderServiceImpl implements ProviderService {
    // CHANGED: final fields + constructor injection without @Autowired on parameters.
    private final ProviderRepository providerRepository;
    private final UserRepository userRepository;

    public ProviderServiceImpl(ProviderRepository providerRepository, UserRepository userRepository) {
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
        // CHANGED: week-rule construction moved to ProviderMappers.mapWeekRules.
        newProvider.setWeekRules(mapWeekRules(request.getRangeStartMinute(), request.getRangeEndMinute()));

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

        // CHANGED: response mapping moved to ProviderMappers.
        return mapUpdatedBusinessName(updateProvider);
    }

    @Override
    public UpdateServiceNameResponse updateServiceName(UpdateServiceNameRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setServiceName(request.getServiceName());
        providerRepository.save(provider);

        // CHANGED: response mapping moved to ProviderMappers.
        return mapUpdatedServiceName(provider);
    }

    @Override
    public UpdatePricePerChunkResponse updatePricePerChunk(UpdatePricePerChunkRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setPricePerChunk(request.getPrice());
        providerRepository.save(provider);

        // CHANGED: response mapping moved to ProviderMappers.
        return mapUpdatedPricePerChunk(provider);
    }

    @Override
    public UpdateTimeChunkResponse updateTimeChunk(UpdateTimeChunkRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        provider.setTimeChunk(new TimeChunk(request.getDurationInMinutes()));
        providerRepository.save(provider);

        // CHANGED: response mapping moved to ProviderMappers.
        return mapUpdatedTimeChunk(provider);
    }

    @Override
    public UpdateWorkingTimeResponse updateWorkingTime(UpdateWorkingTimeRequest request) {
        validateId(request.getUserId());
        Provider provider = getProvider(request.getUserId());
        // CHANGED: week-rule construction moved to ProviderMappers.mapWeekRules.
        provider.setWeekRules(mapWeekRules(request.getRangeStartMinute(), request.getRangeEndMinute()));
        providerRepository.save(provider);

        // CHANGED: response mapping moved to ProviderMappers.
        return mapUpdatedWorkingTime(provider);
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

        // CHANGED: response mapping moved to ProviderMappers.
        return mapDetails(provider);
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
}
