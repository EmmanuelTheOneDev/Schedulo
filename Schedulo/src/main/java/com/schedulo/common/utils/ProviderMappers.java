package com.schedulo.common.utils;

import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;

public class ProviderMappers {

    public static Provider mapRegister(RegisterServiceRequest request) {
        Provider provider = new Provider();
        provider.setUserId(request.getUserId());
        provider.setBusinessName(request.getBusinessName());
        provider.setServiceName(request.getServiceName());
        provider.setPricePerChunk(request.getPrice());
        provider.setTimeChunk(new TimeChunk(request.getDurationInMinutes()));

        return  provider;
    }


    public static RegisterServiceResponse mapProvider(Provider provider) {
        RegisterServiceResponse response = new RegisterServiceResponse();
        response.setUserId(provider.getUserId());
        response.setSlug(provider.getSlug());
        return response;
    }
}
