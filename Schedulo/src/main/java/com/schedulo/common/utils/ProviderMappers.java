package com.schedulo.common.utils;

import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.ServiceItem;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;

public class ProviderMappers {

    public static Provider mapRegister(RegisterServiceRequest request) {
        Provider provider = new Provider();
        provider.setUserId(request.getUserId());
        provider.setBusinessName(request.getBusinessName());
        provider.setTimeZone(request.getTimeZone());
        provider.setWorkingHours(request.getWorkingHours());

        return  provider;
    }

    public static ServiceItem mapServiceItem(Provider provider, RegisterServiceRequest request) {
        ServiceItem item = new ServiceItem();
        item.setServiceName(request.getServiceName());
        item.setDurationInMinutes(request.getDurationInMinutes());
        item.setPrice(request.getPrice());
        item.setActive(true);
        return item;
    }
}
