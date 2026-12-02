package com.cvc.charging.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ChargingEventControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void acceptsCompletedEventAndServesContractCompliantNotification() throws Exception {
        String payload = """
                {
                  "eventId": "EVT-7f3a91",
                  "eventType": "SESSION_COMPLETED",
                  "sessionId": "CS-2026-1124-00981",
                  "vin": "SYNEV1AA1RA900101",
                  "customerId": "CUST-100231",
                  "stationId": "STN-SFO-0142",
                  "connectorType": "CCS1",
                  "occurredAt": "2026-11-24T19:04:31Z",
                  "energyDeliveredKwh": 61.4,
                  "stateOfChargePct": 80.0,
                  "faultCode": null
                }
                """;

        ResponseEntity<String> postResp = postJson("/api/v1/charging-events", payload);
        assertThat(postResp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        JsonNode postBody = objectMapper.readTree(postResp.getBody());
        assertThat(postBody.get("eventId").asText()).isEqualTo("EVT-7f3a91");
        assertThat(postBody.get("notificationsCreated").asInt()).isEqualTo(1);

        // Idempotency: redelivering the same eventId creates no additional notifications.
        ResponseEntity<String> duplicateResp = postJson("/api/v1/charging-events", payload);
        assertThat(duplicateResp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(objectMapper.readTree(duplicateResp.getBody()).get("notificationsCreated").asInt()).isEqualTo(0);

        // Notification lookup matches docs/contracts/customer-notification.v1.schema.json.
        ResponseEntity<String> getResp =
                restTemplate.getForEntity("/api/v1/customers/CUST-100231/notifications", String.class);
        assertThat(getResp.getStatusCode()).isEqualTo(HttpStatus.OK);

        JsonNode notifications = objectMapper.readTree(getResp.getBody());
        assertThat(notifications.isArray()).isTrue();
        assertThat(notifications).hasSize(1);

        JsonNode n = notifications.get(0);
        assertThat(UUID.fromString(n.get("notificationId").asText())).isNotNull();
        assertThat(n.get("customerId").asText()).isEqualTo("CUST-100231");
        assertThat(n.get("sessionId").asText()).isEqualTo("CS-2026-1124-00981");
        assertThat(n.get("channel").asText()).isEqualTo("PUSH");
        assertThat(n.get("templateId").asText()).isEqualTo("charging.completed.v2");
        assertThat(n.get("title").asText()).isEqualTo("Charging complete");
        assertThat(n.get("body").asText())
                .isEqualTo("Hi Avery, charging is complete: 61.4 kWh delivered, battery at 80%.");
        assertThat(n.get("createdAt").isTextual()).isTrue();
        assertThat(Instant.parse(n.get("createdAt").asText())).isNotNull();
    }

    @Test
    void respectsStartNotificationOptInAndChannels() throws Exception {
        String optedOutEvent = """
                {
                  "eventId": "EVT-start-1",
                  "eventType": "SESSION_STARTED",
                  "sessionId": "CS-2026-1124-00982",
                  "vin": "SYNEV1AA1RA900101",
                  "customerId": "CUST-100231",
                  "stationId": "STN-SFO-0142",
                  "occurredAt": "2026-11-24T19:00:00Z"
                }
                """;
        ResponseEntity<String> resp1 = postJson("/api/v1/charging-events", optedOutEvent);
        assertThat(resp1.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(objectMapper.readTree(resp1.getBody()).get("notificationsCreated").asInt()).isEqualTo(0);

        String optedInEvent = """
                {
                  "eventId": "EVT-start-2",
                  "eventType": "SESSION_STARTED",
                  "sessionId": "CS-2026-1124-00983",
                  "vin": "SYNEV1AA1RA900102",
                  "customerId": "CUST-100457",
                  "stationId": "STN-LAX-0011",
                  "occurredAt": "2026-11-24T19:01:00Z"
                }
                """;
        ResponseEntity<String> resp2 = postJson("/api/v1/charging-events", optedInEvent);
        assertThat(resp2.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(objectMapper.readTree(resp2.getBody()).get("notificationsCreated").asInt()).isEqualTo(2);

        ResponseEntity<String> listResp =
                restTemplate.getForEntity("/api/v1/customers/CUST-100457/notifications", String.class);
        assertThat(listResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode list = objectMapper.readTree(listResp.getBody());
        assertThat(list).hasSize(2);
    }

    @Test
    void returnsEmptyListForUnknownCustomerAndRejectsInvalidEvent() {
        ResponseEntity<String> unknownResp =
                restTemplate.getForEntity("/api/v1/customers/CUST-999999/notifications", String.class);
        assertThat(unknownResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(unknownResp.getBody()).isEqualTo("[]");

        String invalidVinPayload = """
                {
                  "eventId": "EVT-bad-vin",
                  "eventType": "SESSION_FAULTED",
                  "sessionId": "CS-2026-1124-00984",
                  "vin": "INVALID",
                  "customerId": "CUST-100231",
                  "stationId": "STN-SFO-0142",
                  "occurredAt": "2026-11-24T19:02:00Z"
                }
                """;
        ResponseEntity<String> badResp = postJson("/api/v1/charging-events", invalidVinPayload);
        assertThat(badResp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handlesInterruptedAndFaultedEventsOverChunkedHttp() throws Exception {
        String interruptedPayload = """
                {
                  "eventId": "EVT-int-1",
                  "eventType": "SESSION_INTERRUPTED",
                  "sessionId": "CS-2026-1124-00985",
                  "vin": "SYNEV1AA1RA900101",
                  "customerId": "CUST-100902",
                  "stationId": "STN-SFO-0142",
                  "occurredAt": "2026-11-24T19:03:00Z",
                  "stateOfChargePct": 42.0
                }
                """;
        String faultedPayload = """
                {
                  "eventId": "EVT-flt-1",
                  "eventType": "SESSION_FAULTED",
                  "sessionId": "CS-2026-1124-00986",
                  "vin": "SYNEV1AA1RA900101",
                  "customerId": "CUST-100902",
                  "stationId": "STN-SFO-0142",
                  "occurredAt": "2026-11-24T19:04:00Z",
                  "faultCode": "GroundFailure"
                }
                """;

        // Exercise embedded Tomcat's HTTP/1.1 chunked transfer-encoding parser.
        byte[] bodyBytes = interruptedPayload.getBytes(StandardCharsets.UTF_8);
        String chunkHex = Integer.toHexString(bodyBytes.length);
        String rawRequest = "POST /api/v1/charging-events HTTP/1.1\r\n"
                + "Host: localhost:" + port + "\r\n"
                + "Content-Type: application/json\r\n"
                + "Transfer-Encoding: chunked\r\n"
                + "Connection: close\r\n"
                + "\r\n"
                + chunkHex + "\r\n"
                + interruptedPayload + "\r\n"
                + "0\r\n"
                + "\r\n";

        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.setSoTimeout(5000);
            OutputStream out = socket.getOutputStream();
            out.write(rawRequest.getBytes(StandardCharsets.UTF_8));
            out.flush();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String statusLine = reader.readLine();
            assertThat(statusLine).startsWith("HTTP/1.1 202");
        }

        ResponseEntity<String> faultResp = postJson("/api/v1/charging-events", faultedPayload);
        assertThat(faultResp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        ResponseEntity<String> listResp =
                restTemplate.getForEntity("/api/v1/customers/CUST-100902/notifications", String.class);
        assertThat(listResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode list = objectMapper.readTree(listResp.getBody());
        assertThat(list).hasSize(2);
        assertThat(list.get(0).get("templateId").asText()).isEqualTo("charging.interrupted.v1");
        assertThat(list.get(0).get("channel").asText()).isEqualTo("EMAIL");
        assertThat(list.get(1).get("templateId").asText()).isEqualTo("charging.faulted.v1");
        assertThat(list.get(1).get("body").asText()).contains("GroundFailure");
    }

    private ResponseEntity<String> postJson(String path, String json) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return restTemplate.postForEntity(path, new HttpEntity<>(json, headers), String.class);
    }
}
