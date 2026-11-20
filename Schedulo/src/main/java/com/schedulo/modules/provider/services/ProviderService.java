package com.schedulo.modules.provider.services;


import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;

public interface ProviderService {

    RegisterServiceResponse registerService(RegisterServiceRequest request);

    UpdateBusinessNameResponse updateBusinessName(UpdateBusinessNameRequest request);
}
