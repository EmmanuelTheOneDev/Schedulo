package com.schedulo.common.utils;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.ProviderDetailsResponse;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdatePricePerChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateTimeChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateWorkingTimeResponse;

import java.util.ArrayList;
import java.util.List;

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

    // ADDED: response mapping moved out of ProviderServiceImpl (mapping does not belong in services).
    public static UpdateBusinessNameResponse mapUpdatedBusinessName(Provider provider) {
        UpdateBusinessNameResponse response = new UpdateBusinessNameResponse();
        response.setUpdatedSlug(provider.getSlug());
        return response;
    }

    // ADDED: response mapping moved out of ProviderServiceImpl.
    public static UpdateServiceNameResponse mapUpdatedServiceName(Provider provider) {
        UpdateServiceNameResponse response = new UpdateServiceNameResponse();
        response.setStatus(true);
        return response;
    }

    // ADDED: response mapping moved out of ProviderServiceImpl.
    public static UpdatePricePerChunkResponse mapUpdatedPricePerChunk(Provider provider) {
        UpdatePricePerChunkResponse response = new UpdatePricePerChunkResponse();
        response.setStatus(true);
        return response;
    }

    // ADDED: response mapping moved out of ProviderServiceImpl.
    public static UpdateTimeChunkResponse mapUpdatedTimeChunk(Provider provider) {
        UpdateTimeChunkResponse response = new UpdateTimeChunkResponse();
        response.setStatus(true);
        return response;
    }

    // ADDED: response mapping moved out of ProviderServiceImpl.
    public static UpdateWorkingTimeResponse mapUpdatedWorkingTime(Provider provider) {
        UpdateWorkingTimeResponse response = new UpdateWorkingTimeResponse();
        response.setStatus(true);
        return response;
    }

    // ADDED: details mapping moved out of ProviderServiceImpl.
    public static ProviderDetailsResponse mapDetails(Provider provider) {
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

    // ADDED: builds the same open-rules-for-every-day list the service used to build inline.
    public static List<DayRule> mapWeekRules(int rangeStartMinute, int rangeEndMinute) {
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
