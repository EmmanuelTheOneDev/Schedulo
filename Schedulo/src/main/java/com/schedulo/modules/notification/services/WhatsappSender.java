package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.data.enums.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Sends approved appointment templates through Meta's WhatsApp Business Cloud API. */
@Component
@ConditionalOnProperty(prefix = "notification.delivery", name = "external-enabled",
        havingValue = "true", matchIfMissing = true)
public class WhatsappSender implements NotificationSender {
    private final RestClient restClient;
    private final String baseUrl;
    private final String phoneNumberId;
    private final String accessToken;
    private final String apiVersion;
    private final String templateName;
    private final String templateLanguage;

    /** Configures the Meta API client from non-secret defaults and deployment-supplied credentials. */
    public WhatsappSender(RestClient.Builder restClientBuilder,
                          @Value("${notification.whatsapp.base-url:https://graph.facebook.com}") String baseUrl,
                          @Value("${notification.whatsapp.phone-number-id:}") String phoneNumberId,
                          @Value("${notification.whatsapp.access-token:}") String accessToken,
                          @Value("${notification.whatsapp.api-version:}") String apiVersion,
                          @Value("${notification.whatsapp.template-name:booking_confirmation}") String templateName,
                          @Value("${notification.whatsapp.template-language:en_US}") String templateLanguage) {
        this.baseUrl = baseUrl;
        this.phoneNumberId = phoneNumberId;
        this.accessToken = accessToken;
        this.apiVersion = apiVersion;
        this.templateName = templateName;
        this.templateLanguage = templateLanguage;
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    /** Identifies this adapter as the WhatsApp channel. */
    @Override
    public NotificationChannel channel() {
        return NotificationChannel.WHATSAPP;
    }

    /** Sends an approved template and includes the stable booking/channel key for status correlation. */
    @Override
    public void send(String recipient, String message, String idempotencyKey) {
        if (baseUrl == null || baseUrl.isBlank() || phoneNumberId == null || phoneNumberId.isBlank()
                || accessToken == null || accessToken.isBlank() || apiVersion == null || apiVersion.isBlank()
                || templateName == null || templateName.isBlank()
                || templateLanguage == null || templateLanguage.isBlank()) {
            throw new IllegalStateException("Meta WhatsApp Cloud API settings are incomplete");
        }
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalStateException("A provider WhatsApp number is required");
        }
        String normalizedRecipient = recipient.replaceAll("\\D", "");
        if (normalizedRecipient.isBlank()) {
            throw new IllegalStateException("The provider WhatsApp number must include digits");
        }

        Map<String, Object> messageBody = Map.of(
                "messaging_product", "whatsapp",
                "recipient_type", "individual",
                "to", normalizedRecipient,
                "type", "template",
                "template", Map.of(
                        "name", templateName,
                        "language", Map.of("code", templateLanguage),
                        "components", List.of(Map.of(
                                "type", "body",
                                "parameters", List.of(Map.of("type", "text", "text", message))))),
                "biz_opaque_callback_data", idempotencyKey);

        restClient.post()
                .uri("/{apiVersion}/{phoneNumberId}/messages", apiVersion, phoneNumberId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(messageBody)
                .retrieve()
                .toBodilessEntity();
    }
}
