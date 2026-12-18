package com.vvdn.ems.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class NotificationClient {

    private final RestClient notificationRestClient;

    public NotificationClient(RestClient notificationRestClient){
        this.notificationRestClient=notificationRestClient;
    }

    public void sendWelcome(Long employeeId, String name, String email) {
        try {
            notificationRestClient.post()
                    .uri("/api/notifications/welcome")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new WelcomeRequest(employeeId, name, email))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Welcome notification sent for employee {}", employeeId);
        }
        catch(RestClientException e){
            log.warn("Could not send welcome notification for employee {}: {}", employeeId, e.getMessage());
        }
    }
    record WelcomeRequest(Long employeeId, String name, String email) {
    }
}