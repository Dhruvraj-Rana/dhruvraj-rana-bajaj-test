package com.example.healthrxwebhookspringboot.webhook.dto;

import lombok.Data;

@Data
public class GenerateWebhookRequest {
    private String name;
    private String regNo;
    private String email;
}
