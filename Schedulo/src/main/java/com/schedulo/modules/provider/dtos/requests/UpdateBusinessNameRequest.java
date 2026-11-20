package com.schedulo.modules.provider.dtos.requests;

import lombok.Data;

@Data
public class UpdateBusinessNameRequest {
    private String userId;
    private String businessName;
}
