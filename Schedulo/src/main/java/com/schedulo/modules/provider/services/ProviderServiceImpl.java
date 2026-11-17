package com.schedulo.modules.provider.services;

import com.schedulo.common.exceptions.InvalidUserException;
import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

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
        Optional<User> user = userRepository.findById(request.getUserId());

        if(user.isEmpty()) throw new InvalidUserException("Invalid User");
        Provider provider = new Provider();


        providerRepository.save(provider);

        return  new RegisterServiceResponse();
    }
}
