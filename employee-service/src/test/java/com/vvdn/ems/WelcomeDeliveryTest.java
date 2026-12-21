package com.vvdn.ems;

import com.vvdn.ems.client.NotificationClient;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class WelcomeDeliveryTest {
    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"CREATED", "BAD_REQUEST", "SERVICE_UNAVAILABLE"})
    void sendsExpectedPayloadWithoutPropagatingHttpFailures(HttpStatus response) {
        var builder = RestClient.builder().baseUrl("http://notifications");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://notifications/api/notifications/welcome"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                    {"employeeId":17,"name":"Zoë","email":"z@example.org"}
                    """))
                .andRespond(withStatus(response));
        new NotificationClient(builder.build()).sendWelcome(17L, "Zoë", "z@example.org");
        server.verify();
    }
}
