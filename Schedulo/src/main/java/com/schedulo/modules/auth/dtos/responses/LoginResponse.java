package com.schedulo.modules.auth.dtos.responses;

import lombok.Data;

@Data
public class LoginResponse {
    private String fullName;
    private boolean status;
    // ADDED: the authenticated user's id, so the frontend can call the provider endpoints
    // (which take userId in the request body) right after login.
    private String userId;
}
