package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.common.exceptions.ProviderAlreadyExistsException;
import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.ServiceItem;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.schedulo.common.utils.ProviderMappers.mapRegister;
import static com.schedulo.common.utils.ProviderMappers.mapServiceItem;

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
        userRepository.findById(request.getUserId())
                .orElseThrow(() -> new InvalidUserException("Invalid User"));

        if (providerRepository.existsByUserId(request.getUserId())) throw new ProviderAlreadyExistsException("User already has a provider profile");


        Provider provider = mapRegister(request);

        provider.setSlug(generateUniqueSlug(request.getBusinessName()));
        ServiceItem item = mapServiceItem(provider, request);

        provider.setService(item);

        Provider saved = providerRepository.save(provider);

        RegisterServiceResponse response = new RegisterServiceResponse();
        response.setUserId(saved.getUserId());
        response.setSlug(saved.getSlug());
        return response;
    }

    private String generateUniqueSlug(String businessName) {
        String base = businessName.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-");
        String slug = base;
        int counter = 2;
        while (providerRepository.existsBySlug(slug)) {
            slug = base + "-" + counter++;
        }
        return slug;
    }
}
