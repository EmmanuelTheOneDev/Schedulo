package com.schedulo.common.utils;

import lombok.Data;

@Data
public class ApiResponse {
    private Object data;
    private boolean status;

    public ApiResponse(Boolean status, Object data){
        this.status = status;
        this.data = data;
    }
}
