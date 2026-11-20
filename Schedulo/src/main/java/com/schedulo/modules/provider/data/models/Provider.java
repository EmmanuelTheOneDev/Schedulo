package com.schedulo.modules.provider.data.models;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.util.List;

@Data
@Document
public class Provider {
    @Id
    private String id;
    private String userId;
    private String slug;
    private String businessName;
    private String timeZone;
    private String serviceName;
    private TimeChunk timeChunk;
    private BigDecimal pricePerChunk;
    private List<DayRule> weekRules;
}
