package com.example.healthrxwebhookspringboot.runner;

import com.example.healthrxwebhookspringboot.webhook.dto.GenerateWebhookRequest;
import com.example.healthrxwebhookspringboot.webhook.dto.GenerateWebhookResponse;
import com.example.healthrxwebhookspringboot.webhook.dto.FinalQueryRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

@Component
public class WebhookChallengeRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(WebhookChallengeRunner.class);

    private static final String GENERATE_WEBHOOK_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

    private final RestTemplate restTemplate;

    public WebhookChallengeRunner(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            GenerateWebhookRequest requestBody = new GenerateWebhookRequest();
            // TODO: Replace with your actual details
            requestBody.setName("Dhruvraj Rana");
            requestBody.setRegNo("22BCT0101");
            requestBody.setEmail("dhruvrajrana@gmail.com");

            log.info("Calling generateWebhook endpoint...");

            ResponseEntity<GenerateWebhookResponse> response = restTemplate.postForEntity(
                    GENERATE_WEBHOOK_URL,
                    requestBody,
                    GenerateWebhookResponse.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.error("Failed to generate webhook. Status: {}, Body: {}",
                        response.getStatusCode(), response.getBody());
                return;
            }

            GenerateWebhookResponse gwResponse = response.getBody();
            log.info("Received webhook URL: {}", gwResponse.getWebhook());
            log.info("Received access token: {}", gwResponse.getAccessToken());


            String finalSqlQuery =
                    "WITH emp_salary AS (\n" +
                    "    SELECT e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, e.DOB, d.DEPARTMENT_NAME,\n" +
                    "           SUM(p.AMOUNT) AS SALARY\n" +
                    "    FROM EMPLOYEE e\n" +
                    "    JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID\n" +
                    "    JOIN PAYMENTS p ON p.EMP_ID = e.EMP_ID\n" +
                    "    WHERE DAY(p.PAYMENT_TIME) <> 1\n" +
                    "    GROUP BY e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, e.DOB, d.DEPARTMENT_NAME\n" +
                    "), ranked AS (\n" +
                    "    SELECT DEPARTMENT_NAME, SALARY,\n" +
                    "           CONCAT(FIRST_NAME, ' ', LAST_NAME) AS EMPLOYEE_NAME,\n" +
                    "           TIMESTAMPDIFF(YEAR, DOB, CURDATE()) AS AGE,\n" +
                    "           ROW_NUMBER() OVER (PARTITION BY DEPARTMENT_NAME ORDER BY SALARY DESC) AS rn\n" +
                    "    FROM emp_salary\n" +
                    ")\n" +
                    "SELECT DEPARTMENT_NAME, SALARY, EMPLOYEE_NAME, AGE\n" +
                    "FROM ranked\n" +
                    "WHERE rn = 1\n" +
                    "ORDER BY DEPARTMENT_NAME;";

            FinalQueryRequest finalQueryRequest = new FinalQueryRequest();
            finalQueryRequest.setFinalQuery(finalSqlQuery);


            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            headers.set("Authorization", gwResponse.getAccessToken());

            HttpEntity<FinalQueryRequest> finalRequestEntity =
                    new HttpEntity<>(finalQueryRequest, headers);

            log.info("Submitting final SQL query to webhook...");

            ResponseEntity<String> submitResponse = restTemplate.exchange(
                    gwResponse.getWebhook(),  // webhook URL from API response
                    HttpMethod.POST,
                    finalRequestEntity,
                    String.class
            );

            log.info("Webhook submission response status: {}", submitResponse.getStatusCode());
            log.info("Webhook submission response body: {}", submitResponse.getBody());

        } catch (RestClientException e) {
            log.error("Error while calling webhook APIs", e);
        } catch (Exception e) {
            log.error("Unexpected error in WebhookChallengeRunner", e);
        }
    }
}
