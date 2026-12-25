package com.ximilib.infrastructure.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Kiểm thử xác thực thanh toán SePay (BUG-2)")
class SePayPaymentGatewayTest {

    @Test
    @DisplayName("Từ chối paymentCode null/blank hoặc expectedAmount <= 0")
    void rejectsInvalidInputs() {
        String json = "{\"transactions\":[{\"amount_in\":\"50000.00\",\"transaction_content\":\"XMLPP001\"}]}";
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(json, null, new BigDecimal("50000")));
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(json, "   ", new BigDecimal("50000")));
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(json, "XMLPP001", null));
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(json, "XMLPP001", BigDecimal.ZERO));
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(json, "XMLPP001", new BigDecimal("-100")));
    }

    @Test
    @DisplayName("Chỉ khớp paymentCode trong trường transaction_content, không khớp ở trường khác")
    void matchesOnlyTransactionContentField() {
        String wrongFieldJson = "{\"transactions\":[{\"reference_number\":\"XMLPP001\",\"amount_in\":\"50000.00\",\"transaction_content\":\"Chuyen khoan khac\"}]}";
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(wrongFieldJson, "XMLPP001", new BigDecimal("50000")));

        String validJson = "{\"transactions\":[{\"amount_in\":\"50000.00\",\"transaction_content\":\"Thanh toan XMLPP001\"}]}";
        assertTrue(SePayPaymentGateway.matchesPaymentCodeAndAmount(validJson, "XMLPP001", new BigDecimal("50000")));
        assertFalse(SePayPaymentGateway.matchesPaymentCodeAndAmount(validJson, "XMLPP001", new BigDecimal("60000")));
    }
}
