package com.careride.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "razorpay")
public record RazorpayProperties(
        String keyId,
        String keySecret,
        String webhookSecret,
        String currency,
        String companyName,
        long pendingTtlMinutes
) {

    public boolean isConfigured() {
        return keyId != null && !keyId.isBlank() && keySecret != null && !keySecret.isBlank();
    }

    public String resolvedCurrency() {
        return currency == null || currency.isBlank() ? "INR" : currency;
    }

    public String resolvedCompanyName() {
        return companyName == null || companyName.isBlank() ? "CareRide" : companyName;
    }
}
