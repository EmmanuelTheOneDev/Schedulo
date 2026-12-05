package com.schedulo.modules.auth.data.models;

import com.schedulo.modules.auth.data.enums.Role;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document
public class User {
    @Id
    private String id;
    private String email;
    private String fullName;
    private String phoneNumber;
    private String password;
    private Role userRole;
    private LocalDateTime createdAt;
}
