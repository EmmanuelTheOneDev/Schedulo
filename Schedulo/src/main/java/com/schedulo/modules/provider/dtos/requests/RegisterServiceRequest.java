package com.schedulo.modules.provider.dtos.requests;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RegisterServiceRequest {
    @NotBlank(message = "UserId is required")
    private String userId;

    @NotBlank(message = "BusinessId is required")
    private String businessName;

    @NotBlank(message = "Input Name of service")
    private String serviceName;

    @NotBlank(message = "Duration is required")
    private int durationInMinutes;

    @NotNull(message = "Cost of service per session is required")
    @PositiveOrZero(message = "Price cannot be negative")
    private BigDecimal price;


    @NotNull(message = "Time cannot be Null")
    @PositiveOrZero(message = "Quantity cannot be less than Zero")
    private int rangeStartMinute;

    @NotNull(message = "Time cannot be Null")
    @Min(value = 15, message = "End time must be at least 15mins")
    private int rangeEndMinute;
}
