package com.schedulo.common.utils;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.responses.ProviderDetailsResponse;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for ProviderMappers - pure mapping, no Spring context. */
class ProviderMappersTest {

    private Provider provider() {
        Provider provider = new Provider();
        provider.setUserId("user-1");
        provider.setBusinessName("Clay Clinic");
        provider.setSlug("clay-clinic");
        provider.setServiceName("Massage");
        provider.setPricePerChunk(new BigDecimal("5000.00"));
        provider.setTimeZone("GMT+01:00");
        provider.setTimeChunk(new TimeChunk(45));
        provider.setWeekRules(List.of(new DayRule()));
        return provider;
    }

    @Test
    void mapRegister_copiesRequestFieldsIntoProvider() {
        RegisterServiceRequest request = new RegisterServiceRequest();
        request.setUserId("user-1");
        request.setBusinessName("Clay Clinic");
        request.setServiceName("Massage");
        request.setDurationInMinutes(45);
        request.setPrice(new BigDecimal("5000.00"));

        Provider mapped = ProviderMappers.mapRegister(request);

        assertEquals("user-1", mapped.getUserId());
        assertEquals("Clay Clinic", mapped.getBusinessName());
        assertEquals("Massage", mapped.getServiceName());
        assertEquals(new BigDecimal("5000.00"), mapped.getPricePerChunk());
        assertEquals(45, mapped.getTimeChunk().getChunkDuration());
    }

    @Test
    void mapProvider_returnsUserIdAndSlug() {
        RegisterServiceResponse response = ProviderMappers.mapProvider(provider());

        assertEquals("user-1", response.getUserId());
        assertEquals("clay-clinic", response.getSlug());
    }

    @Test
    void mapUpdatedBusinessName_returnsUpdatedSlug() {
        UpdateBusinessNameResponse response = ProviderMappers.mapUpdatedBusinessName(provider());

        assertEquals("clay-clinic", response.getUpdatedSlug());
    }

    @Test
    void mapUpdatedResponses_allReportStatusTrue() {
        Provider provider = provider();

        assertTrue(ProviderMappers.mapUpdatedServiceName(provider).isStatus());
        assertTrue(ProviderMappers.mapUpdatedPricePerChunk(provider).isStatus());
        assertTrue(ProviderMappers.mapUpdatedTimeChunk(provider).isStatus());
        assertTrue(ProviderMappers.mapUpdatedWorkingTime(provider).isStatus());
    }

    @Test
    void mapDetails_returnsAllProviderSettings() {
        ProviderDetailsResponse response = ProviderMappers.mapDetails(provider());

        assertEquals("user-1", response.getUserId());
        assertEquals("Clay Clinic", response.getBusinessName());
        assertEquals("clay-clinic", response.getSlug());
        assertEquals("Massage", response.getServiceName());
        assertEquals("GMT+01:00", response.getTimeZone());
        assertEquals(45, response.getChunkDuration());
        assertEquals(new BigDecimal("5000.00"), response.getPricePerChunk());
        assertEquals(1, response.getWeekRules().size());
    }

    @Test
    void mapDetails_returnsZeroDurationWhenTimeChunkIsMissing() {
        Provider provider = provider();
        provider.setTimeChunk(null);

        ProviderDetailsResponse response = ProviderMappers.mapDetails(provider);

        assertEquals(0, response.getChunkDuration());
        assertEquals(1, response.getWeekRules().size());
    }

    @Test
    void mapWeekRules_createsOneOpenRulePerDayWithRequestedRange() {
        List<DayRule> rules = ProviderMappers.mapWeekRules(540, 1020);

        assertEquals(7, rules.size());
        assertEquals(List.of(DaysOfTheWeek.values()), rules.stream().map(DayRule::getDay).toList());
        assertTrue(rules.stream().allMatch(rule -> rule.isOpen()
                && rule.getRangeStartMinute() == 540
                && rule.getRangeEndMinute() == 1020));
    }
}
