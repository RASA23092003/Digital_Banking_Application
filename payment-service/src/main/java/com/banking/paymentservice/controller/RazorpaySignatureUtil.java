
package com.banking.paymentservice.controller;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class RazorpaySignatureUtil {

    public static boolean verifySignature(
            String orderId,
            String paymentId,
            String signature,
            String secret) {

        try {
            String payload = orderId + "|" + paymentId;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
            );

            mac.init(key);

            byte[] hash = mac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder generatedSignature = new StringBuilder();

            for (byte b : hash) {
                generatedSignature.append(
                    String.format("%02x", b & 0xff)
                );
            }

            return MessageDigest.isEqual(
                generatedSignature.toString().getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
            );

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
