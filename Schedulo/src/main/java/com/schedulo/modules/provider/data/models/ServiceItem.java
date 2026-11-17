package com.schedulo.modules.provider.data.models;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ServiceItem {
    private String serviceName;
    private int durationInMinutes;
    private BigDecimal price;
    private boolean active;
}
