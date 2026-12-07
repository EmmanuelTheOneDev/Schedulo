package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.data.enums.NotificationChannel;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

/** Tests the WhatsApp Cloud API request contract without sending real messages. */
class WhatsappSenderTest {

    @Test
    void send_postsApprovedAppointmentTemplateToMetaCloudApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        WhatsappSender sender = new WhatsappSender(
                builder, "https://graph.facebook.com", "phone-id", "secret-token", "v23.0",
                "booking_confirmation", "en_US");
        server.expect(requestTo("https://graph.facebook.com/v23.0/phone-id/messages"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer secret-token"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "messaging_product":"whatsapp",
                          "recipient_type":"individual",
                          "to":"15551234567",
                          "type":"template",
                          "template":{"name":"booking_confirmation","language":{"code":"en_US"},
                            "components":[{"type":"body","parameters":[{"type":"text","text":"Appointment details"}]}]},
                          "biz_opaque_callback_data":"booking-1-WHATSAPP"
                        }
                        """))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        sender.send("+1 (555) 123-4567", "Appointment details", "booking-1-WHATSAPP");

        server.verify();
        assertEquals(NotificationChannel.WHATSAPP, sender.channel());
    }

    @Test
    void send_rejectsMissingCloudApiCredentials() {
        WhatsappSender sender = new WhatsappSender(
                RestClient.builder(), "https://graph.facebook.com", "", "", "v23.0",
                "booking_confirmation", "en_US");

        assertThrows(IllegalStateException.class,
                () -> sender.send("+15551234567", "Appointment details", "booking-1-WHATSAPP"));
    }
}