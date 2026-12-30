package com.banking.paymentservice.service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

public class RazorPayService {

    public static boolean verifySignature(
            String orderId,
            String paymentId,
            String signature,
            String secret) {

        try {
            String payload = orderId + "|" + paymentId;

            Mac sha256Hmac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey =
                new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
                );

            sha256Hmac.init(secretKey);

            byte[] hash = sha256Hmac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8)
            );

            String generatedSignature = HexFormat.of()
                .formatHex(hash);

            return MessageDigest.isEqual(
                generatedSignature.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
            );

        } catch (Exception e) {
            throw new RuntimeException(
                "Signature verification error", e
            );
        }
    }
}
