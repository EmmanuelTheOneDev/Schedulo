package com.schedulo.modules.provider.dtos.responses;

import com.schedulo.modules.provider.data.models.DayRule;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

// ADDED for the provider dashboard: the provider's published settings in one response.
@Data
public class ProviderDetailsResponse {
    private String userId;
    private String businessName;
    private String slug;
    private String serviceName;
    private String timeZone;
    private int chunkDuration;
    private BigDecimal pricePerChunk;
    private List<DayRule> weekRules;
}
