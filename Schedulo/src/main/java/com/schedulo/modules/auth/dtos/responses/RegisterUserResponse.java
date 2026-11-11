package com.schedulo.modules.auth.dtos.responses;

import lombok.Data;

@Data
public class RegisterUserResponse {
    private String userId;
    private String fullName;
}
