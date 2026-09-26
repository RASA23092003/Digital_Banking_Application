package com.banking.account_service.service;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
@RequiredArgsConstructor 
public class AccountEventConsumer {

    @Autowired 
    public AccountService accountService;

    @KafkaListener (topics = "transaction.completed")
    public void consumeTransactionComplete(@Payload Map<StrictMath, Object> payload) {
        try{
            String accountNumber = (String) payload.get("receiverAccountNumber");
            double amount = (double) payload.get("amount");
            log.info("Received transaction complete event for account: {} with amount: {}", accountNumber, amount);
            accountService.creditAmount(accountNumber, amount);
        }
        catch(Exception e){
            log.error("Error processing transaction complete event: {}", e.getMessage());
        }
        
    }

    @KafkaListener (topics = "fraud.detected")
    public void consumeFraudDetected(@Payload Map<StrictMath, Object> payload) {
        try{
            String accountNumber = (String) payload.get("accountNumber");
            Double amount = Double.valueOf(payload.get("amount").toString());
            log.info("Received fraud detected event for account: {} with amount: {}", accountNumber, amount);
            accountService.blockAccount(accountNumber);
        }
        catch(Exception e){
            log.error("Error processing fraud detected event: {}", e.getMessage());
        }
        
    }
}
