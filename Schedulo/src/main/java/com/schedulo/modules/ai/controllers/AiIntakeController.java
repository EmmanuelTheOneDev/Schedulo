package com.schedulo.modules.ai.controllers;

import com.schedulo.common.utils.ApiResponse;
import com.schedulo.modules.ai.dtos.requests.AiIntakeRequest;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;
import com.schedulo.modules.ai.services.AiIntakeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Conversation endpoint only; confirmations go through BookingController.bookMeeting. */
@RestController
@RequestMapping("/api/ai")
public class AiIntakeController {
    private final AiIntakeService aiIntakeService;

    public AiIntakeController(AiIntakeService aiIntakeService) {
        this.aiIntakeService = aiIntakeService;
    }

    @PostMapping("/intake")
    public ResponseEntity<ApiResponse> intake(@Valid @RequestBody AiIntakeRequest request) {
        AiIntakeResponse response = aiIntakeService.intake(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }
}
