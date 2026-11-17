package com.schedulo.modules.provider.dtos.requests;

import com.schedulo.modules.provider.data.models.WorkingHour;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class RegisterServiceRequest {
    @NotBlank(message = "UserId is required")
    private String userId;
    @NotBlank(message = "BusinessId is required")
    private String businessName;
    private String timeZone;
    private List<WorkingHour> workingHours;
    @NotBlank(message = "Input Name of service")
    private String serviceName;
    @NotBlank(message = "Duration is required")
    private int durationInMinutes;
    @NotBlank(message = "Cost of service per session is required")
    private BigDecimal price;
}
