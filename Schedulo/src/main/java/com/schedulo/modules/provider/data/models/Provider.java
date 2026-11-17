package com.schedulo.modules.provider.data.models;

import lombok.Data;
import org.springframework.data.annotation.Id;

import java.util.List;

@Data
public class Provider {
    @Id
    private String id;
    private String userId;
    private String slug;
    private String businessName;
    private String timeZone;
    private List<WorkingHour> workingHours;
    private ServiceItem service;
}
