package com.banking.paymentservice.controller;

import java.util.Map;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class RazorPayController {

    //private final RazorpaySignatureUtil razorpaySignatureUtil;

    @Value("${razorpay.key-secret}")
    private String razorpaySecret;

  
@PostMapping("/verify")
public ResponseEntity<?> verifyPayment(
        @RequestBody Map<String, String> data) {

    try {

        String paymentId =
                data.get("razorpay_payment_id");

        String orderId =
                data.get("razorpay_order_id");

        String signature =
                data.get("razorpay_signature");

        if (paymentId == null ||
            orderId == null ||
            signature == null) {

            return ResponseEntity.badRequest().body(
                Map.of(
                    "status", "failed",
                    "message", "Missing payment details"
                )
            );
        }

        boolean verified =
                RazorpaySignatureUtil.verifySignature(
                    orderId,
                    paymentId,
                    signature,
                    razorpaySecret
                );

        if (verified) {
            return ResponseEntity.ok(
                Map.of(
                    "status", "success",
                    "message", "Payment verified successfully"
                )
            );
        }

        return ResponseEntity.badRequest().body(
            Map.of(
                "status", "failed",
                "message", "Invalid payment signature"
            )
        );

    } catch (Exception e) {

        e.printStackTrace();

        return ResponseEntity.internalServerError().body(
            Map.of(
                "status", "error",
                "message", "Payment verification error"
            )
        );
    }
}

}
