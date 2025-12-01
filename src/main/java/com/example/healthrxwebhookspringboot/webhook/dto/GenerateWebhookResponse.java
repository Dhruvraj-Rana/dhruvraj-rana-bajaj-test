package com.example.healthrxwebhookspringboot.webhook.dto;

import lombok.Data;

@Data
public class GenerateWebhookResponse {
    private String webhook;
    private String accessToken;
}
