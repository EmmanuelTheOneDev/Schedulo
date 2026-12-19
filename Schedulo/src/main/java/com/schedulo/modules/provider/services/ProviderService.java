package com.schedulo.modules.provider.services;


import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdatePricePerChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateServiceNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateTimeChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateWorkingTimeRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdatePricePerChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateTimeChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateWorkingTimeResponse;

public interface ProviderService {

    RegisterServiceResponse registerService(RegisterServiceRequest request);

    UpdateBusinessNameResponse updateBusinessName(UpdateBusinessNameRequest request);

    UpdateServiceNameResponse updateServiceName(UpdateServiceNameRequest request);

    UpdatePricePerChunkResponse updatePricePerChunk(UpdatePricePerChunkRequest request);

    UpdateTimeChunkResponse updateTimeChunk(UpdateTimeChunkRequest request);

    UpdateWorkingTimeResponse updateWorkingTime(UpdateWorkingTimeRequest request);

    // ADDED for the provider dashboard: one call returns the provider's published settings.
    com.schedulo.modules.provider.dtos.responses.ProviderDetailsResponse getProviderDetails(String userId);
}
