package com.schedulo.modules.provider.services;


import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;

public interface ProviderService {

    RegisterServiceResponse registerService(RegisterServiceRequest request);
}
