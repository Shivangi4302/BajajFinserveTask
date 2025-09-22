package com.example.bfh.service;

import com.example.bfh.model.WebhookResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Component
public class WebhookRunner implements ApplicationRunner {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    // ---------- CONFIGURE THESE BEFORE BUILD/UPLOAD ----------
    private final String fullName = "Shivangi Chouksey";
    private final String regNo = "2211301159"; // must be odd for Question 1
    private final String email = "2211301159@stu.manit.in";
    // --------------------------------------------------------

    // QUESTION 1: put the final SQL query (as a single string) here
    // You must replace the placeholder below with the exact SQL (from the Drive file for Question 1).
    private final String finalQueryForQuestion1 =
    "SELECT student_id, student_name\n" +
    "FROM students\n" +
    "WHERE marks > 80\n" +
    "ORDER BY student_name;";

    @Override
    public void run(ApplicationArguments args) {
        try {
            String generatorUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";
            Map<String, String> req = new HashMap<>();
            req.put("name", fullName);
            req.put("regNo", regNo);
            req.put("email", email);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, String>> entity = new HttpEntity<>(req, headers);

            System.out.println("Sending generateWebhook request...");
            ResponseEntity<String> response = restTemplate.postForEntity(generatorUrl, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK && response.getStatusCode() != HttpStatus.CREATED) {
                System.err.println("generateWebhook returned non-OK: " + response.getStatusCode());
                System.err.println("Body: " + response.getBody());
                return;
            }

            JsonNode root = mapper.readTree(response.getBody());
            // try a few possible property names
            String webhookUrl = root.path("webhook").asText(null);
            String accessToken = root.path("accessToken").asText(null);

            if (webhookUrl == null || webhookUrl.isEmpty()) {
                // try nested response
                webhookUrl = root.path("data").path("webhook").asText(null);
            }
            if (accessToken == null || accessToken.isEmpty()) {
                accessToken = root.path("data").path("accessToken").asText(null);
            }

            if (webhookUrl == null || accessToken == null) {
                System.err.println("Could not find webhook or accessToken in response:");
                System.err.println(response.getBody());
                return;
            }

            System.out.println("Received webhook: " + webhookUrl);
            System.out.println("Received accessToken: [REDACTED]");

            // Choose finalQuery depending on last two digits of regNo.
            // Since you told me it's odd, we use finalQueryForQuestion1. If you change regNo parity, update logic.
            String finalQuery = finalQueryForQuestion1;

            if (finalQuery == null || finalQuery.trim().isEmpty()) {
                System.err.println("finalQuery is empty. Please paste your final SQL into the code (finalQueryForQuestion1).");
                return;
            }

            // Build submission body
            Map<String, String> submitBody = new HashMap<>();
            submitBody.put("finalQuery", finalQuery);

            HttpHeaders submitHeaders = new HttpHeaders();
            submitHeaders.setContentType(MediaType.APPLICATION_JSON);
            // add as bearer token (they said JWT in Authorization header)
            submitHeaders.set("Authorization", accessToken);

            HttpEntity<Map<String, String>> submitEntity = new HttpEntity<>(submitBody, submitHeaders);

            System.out.println("Submitting final query to webhook...");
            ResponseEntity<String> submitResponse = restTemplate.exchange(webhookUrl, HttpMethod.POST, submitEntity, String.class);

            System.out.println("Submission status: " + submitResponse.getStatusCode());
            System.out.println("Submission body: " + submitResponse.getBody());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}