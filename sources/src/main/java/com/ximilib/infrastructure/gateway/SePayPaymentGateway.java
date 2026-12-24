package com.ximilib.infrastructure.gateway;

import com.ximilib.application.port.PaymentGateway;
import com.ximilib.infrastructure.config.DatabaseConfig;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SePayPaymentGateway implements PaymentGateway {

    private DatabaseConfig config() {
        return DatabaseConfig.getInstance();
    }

    @Override public String getBankCode() { return config().getSepayBankCode(); }
    @Override public String getAccountNo() { return config().getSepayAccountNo(); }
    @Override public String getAccountName() { return config().getSepayAccountName(); }
    @Override public boolean isAutoVerifyEnabled() { return !config().getSepayApiToken().isBlank(); }

    @Override
    public String buildQrImageUrl(String paymentCode, BigDecimal amount) {
        String encodedContent = URLEncoder.encode(paymentCode, StandardCharsets.UTF_8);
        String encodedName = URLEncoder.encode(getAccountName(), StandardCharsets.UTF_8);
        long amountLong = amount != null ? amount.longValue() : 0;
        return String.format(
            "https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s",
            getBankCode(), getAccountNo(), amountLong, encodedContent, encodedName
        );
    }

    @Override
    public boolean verifyPayment(String paymentCode, BigDecimal expectedAmount) {
        String token = config().getSepayApiToken();
        if (token.isBlank()) return false;
        try {
            URL url = URI.create("https://my.sepay.vn/userapi/transactions/list?limit=20").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Content-Type", "application/json");
            if (conn.getResponseCode() != 200) return false;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            return matchesPaymentCodeAndAmount(sb.toString(), paymentCode, expectedAmount);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean matchesPaymentCodeAndAmount(String json, String paymentCode, BigDecimal expectedAmount) {
        if (json == null || json.isBlank()) return false;
        Pattern codePattern = Pattern.compile("(?<![A-Za-z0-9])" + Pattern.quote(paymentCode) + "(?![A-Za-z0-9])");
        BigDecimal target = expectedAmount != null ? expectedAmount : BigDecimal.ZERO;
        for (String block : json.split("\\{")) {
            if (!codePattern.matcher(block).find()) continue;
            Matcher amtMatcher = Pattern.compile("\"amount_in\"\\s*:\\s*\"?([0-9]+(?:\\.[0-9]+)?)\"?").matcher(block);
            if (amtMatcher.find() && new BigDecimal(amtMatcher.group(1)).compareTo(target) >= 0) {
                return true;
            }
        }
        return false;
    }
}
