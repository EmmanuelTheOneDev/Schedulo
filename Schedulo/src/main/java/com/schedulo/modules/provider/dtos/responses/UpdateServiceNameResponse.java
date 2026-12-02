package com.schedulo.modules.provider.dtos.responses;

import lombok.Data;

@Data
public class UpdateServiceNameResponse {
    private boolean status;

    public UpdateServiceNameResponse(){
        this.status = false;
    }
}
