package com.ximilib.infrastructure.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Kiểm thử mã hóa CCCD AES-GCM và tương thích ngược ECB (BUG-6)")
class SecurityUtilTest {

    private static final String TEST_KEY = "UnitTestingAesSecretKeyForSecurityUtil2026";

    @BeforeEach
    void setUp() {
        SecurityUtil.setTestAesKey(TEST_KEY);
    }

    @AfterEach
    void tearDown() {
        SecurityUtil.clearTestAesKey();
    }

    @Test
    @DisplayName("encryptAes() dùng AES/GCM/NoPadding với IV ngẫu nhiên, không tạo bản mã tất định")
    void encryptAesProducesRandomizedGcmCiphertext() {
        String c1 = SecurityUtil.encryptAes("048203001234");
        String c2 = SecurityUtil.encryptAes("048203001234");

        assertTrue(c1.startsWith("GCM:"));
        assertTrue(c2.startsWith("GCM:"));
        assertNotEquals(c1, c2);
        assertEquals("048203001234", SecurityUtil.decryptAes(c1));
        assertEquals("048203001234", SecurityUtil.decryptAes(c2));
    }

    @Test
    @DisplayName("decryptAes() vẫn giải mã được dữ liệu AES/ECB cũ không có tiền tố GCM:")
    void decryptAesSupportsLegacyEcbCiphertext() throws Exception {
        byte[] keyBytes = MessageDigest.getInstance("SHA-256").digest(TEST_KEY.getBytes(StandardCharsets.UTF_8));
        SecretKeySpec spec = new SecretKeySpec(Arrays.copyOf(keyBytes, 32), "AES");
        Cipher ecb = Cipher.getInstance("AES/ECB/PKCS5Padding");
        ecb.init(Cipher.ENCRYPT_MODE, spec);
        String legacyCipher = Base64.getEncoder().encodeToString(ecb.doFinal("048203009999".getBytes(StandardCharsets.UTF_8)));

        assertEquals("048203009999", SecurityUtil.decryptAes(legacyCipher));
    }
}
