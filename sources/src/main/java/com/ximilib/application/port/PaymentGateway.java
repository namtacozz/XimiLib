package com.ximilib.application.port;

import java.math.BigDecimal;

public interface PaymentGateway {
    String getBankCode();
    String getAccountNo();
    String getAccountName();
    boolean isAutoVerifyEnabled();
    String buildQrImageUrl(String paymentCode, BigDecimal amount);
    boolean verifyPayment(String paymentCode, BigDecimal expectedAmount);
}
