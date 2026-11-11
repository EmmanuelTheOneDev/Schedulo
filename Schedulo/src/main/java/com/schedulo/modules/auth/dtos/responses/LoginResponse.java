package com.schedulo.modules.auth.dtos.responses;

import lombok.Data;

@Data
public class LoginResponse {
    private String fullName;
    private boolean status;
}
