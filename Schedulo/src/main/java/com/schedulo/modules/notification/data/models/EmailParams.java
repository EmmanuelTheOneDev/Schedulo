package com.schedulo.modules.notification.data.models;

import lombok.Data;

@Data
public class EmailParams extends Params{
    private String email;
    private String message;
}
