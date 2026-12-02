package com.schedulo.modules.provider.dtos.requests;

import lombok.Data;

@Data
public class UpdateServiceNameRequest {
    private String userId;
    private String serviceName;

}
