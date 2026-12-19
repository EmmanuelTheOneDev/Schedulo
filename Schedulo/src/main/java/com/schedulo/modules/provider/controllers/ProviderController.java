package com.schedulo.modules.provider.controllers;

import com.schedulo.common.utils.ApiResponse;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdatePricePerChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateServiceNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateTimeChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateWorkingTimeRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdatePricePerChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateTimeChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateWorkingTimeResponse;
import com.schedulo.modules.provider.services.ProviderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/userId")
public class ProviderController {
    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) { this.providerService = providerService;}

    @PostMapping("/new-service-name")
    public ResponseEntity<ApiResponse> registerService(@Valid @RequestBody RegisterServiceRequest request) {
        RegisterServiceResponse response = providerService.registerService(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse(true, response));
    }

    @PutMapping("/business-name")
    public ResponseEntity<ApiResponse> updateBusinessName(@Valid @RequestBody UpdateBusinessNameRequest request) {
        UpdateBusinessNameResponse response = providerService.updateBusinessName(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }

    @PutMapping("/update-service-name")
    public ResponseEntity<ApiResponse> updateServiceName(@Valid @RequestBody UpdateServiceNameRequest request) {
        UpdateServiceNameResponse response = providerService.updateServiceName(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }

    @PutMapping("/price-per-chunk")
    public ResponseEntity<ApiResponse> updatePricePerChunk(@Valid @RequestBody UpdatePricePerChunkRequest request) {
        UpdatePricePerChunkResponse response = providerService.updatePricePerChunk(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }

    @PutMapping("/time-chunk")
    public ResponseEntity<ApiResponse> updateTimeChunk(@Valid @RequestBody UpdateTimeChunkRequest request) {
        UpdateTimeChunkResponse response = providerService.updateTimeChunk(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }

    @PutMapping("/working-time")
    public ResponseEntity<ApiResponse> updateWorkingTime(@Valid @RequestBody UpdateWorkingTimeRequest request) {
        UpdateWorkingTimeResponse response = providerService.updateWorkingTime(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }

    // ADDED for the provider dashboard: one call returns the provider's published settings.
    // The path variable is named explicitly because the build does not use the -parameters flag.
    @GetMapping("/provider/{userId}")
    public ResponseEntity<ApiResponse> getProviderDetails(@PathVariable("userId") String userId) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse(true, providerService.getProviderDetails(userId)));
    }
}
