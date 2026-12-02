package com.schedulo.modules.provider.dtos.requests;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdatePricePerChunkRequest {
    private String userId;
    private BigDecimal price;
}