package com.banking.transactionservice.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.banking.transactionservice.client.AccountServiceClient;
import com.banking.transactionservice.dto.TransactionResponse;
import com.banking.transactionservice.dto.TransferRequest;
import com.banking.transactionservice.entity.Transaction;
import com.banking.transactionservice.entity.TransactionStatus;
import com.banking.transactionservice.entity.TransactionType;
import com.banking.transactionservice.event.TransactionCompletedEvent;
import com.banking.transactionservice.event.TransactionInitiatedEvent;
import com.banking.transactionservice.repository.TransactionRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
@Transactional 
@RequiredArgsConstructor 
public class TransactionService {
    
   
    private  final TransactionRepository transactionRepository;

    
    private final AccountServiceClient accountServiceClient;
     
    private final KafkaTemplate<String,Object> kafkaTemplate;
    private final RedisTemplate redisTemplate;

    private static final String TRANSACTION_INITIATED_TOPIC="transaction.initiated";
    private static final String TRANSACTION_COMPLETED_TOPIC="transaction.completed";
    private static final String TRANSACTION_REFUNDED_TOPIC="transaction.refunded";
    private static final String FRAUD_DETECTED_TPIC="fraud.detected";


    /*
    SAGA stage 1: Transaction Initiated
    Save the transaction with status PROCESSING
    deduct the amount from the sender account and publish an event to the message kafka
    publish an event to the message kafka and check for fraud detection service to verify the transaction
    If fraud detection service approves the transaction, update the status to COMPLETED and publish an event
        credit the amount to the receiver account and publish an event
    If fraud detection service rejects the transaction, update the status to FAILED and publish an event
        refund the amount to the sender account and publish an event

    */

    public TransactionResponse transfer(TransferRequest request) {
        // Logic to perform the transfer
        log.info("Performing transfer from account: {} to account: {}", request.getSenderAccountNumber(), request.getReceiverAccountNumber());

        //SAGA stage 1: Deduct money from sender and Transaction Initiated
        accountServiceClient.deductBalance(request.getSenderAccountNumber(), request.getAmount());

        Transaction transaction=new Transaction();
        transaction.setSenderAccountNumber(request.getSenderAccountNumber());
        transaction.setReceiverAccountNumber(request.getReceiverAccountNumber());   
        transaction.setAmount(request.getAmount());
        transaction.setStatus(TransactionStatus.PROCESSING);
        transaction.setTransactionType(TransactionType.TRANSFER);
        transaction.setDescription(request.getDescription());
        transaction.setReferenceNo(UUID.randomUUID().toString());
        transactionRepository.save(transaction);
        log.info("Transaction saved as Processing and initiated with ID: {} and reference number: {}", transaction.getId(), transaction.getReferenceNo());

        //step 2 : publish for fraud detection service to verify the transaction
        TransactionInitiatedEvent initialEvent=new TransactionInitiatedEvent();
        initialEvent.setTransactionId(transaction.getId());
        initialEvent.setSenderAccountNumber(transaction.getSenderAccountNumber());
        initialEvent.setReceiverAccountNumber(transaction.getReceiverAccountNumber());
        initialEvent.setAmount(transaction.getAmount());
        initialEvent.setDescription(transaction.getDescription());

        kafkaTemplate.send(TRANSACTION_INITIATED_TOPIC,transaction.getId(), initialEvent);
        log.info("Transaction Initiated event published to topic: {} for transaction ID: {}", TRANSACTION_INITIATED_TOPIC, transaction.getId());

        return maptoResponse(transaction);
    }

    //get transaction by id
    public TransactionResponse getTransactionById(String transactionId) {
        Transaction transaction=transactionRepository.findById(transactionId).orElseThrow(()-> new RuntimeException("Transaction not found with ID: "+transactionId));
        return maptoResponse(transaction);
    }

    //get transaction history for an account number
    public List<TransactionResponse> getTransactionHistory(String accountNumber) {
        List<Transaction> transactions=transactionRepository.findBySenderAccountNumberOrderByCreatedAtDesc(accountNumber);
        return transactions.stream().map(this::maptoResponse).toList();
    }

    //verify otp for a transaction
    public TransactionResponse verifyOTP(String transactionId, String otp) {
        Transaction transaction=transactionRepository.findById(transactionId).orElseThrow(()-> new RuntimeException("Transaction not found with ID: "+transactionId));
        String otpKey="verification:otp"+transactionId;
        String storedOtp=(String) redisTemplate.opsForValue().get(otpKey);
        if(storedOtp==null){
            log.warn("OTP expried for transsaction: {}",transactionId);
            compensateTransaction(transaction,"OTP expried - Transaction cancelled and ampount refunded");
            return  maptoResponse(transaction);
        }
        if(! storedOtp.equals(otp)){
            log.warn("Wrong OTP - blocking account and refunding: {}",transactionId);
            redisTemplate.delete(otpKey);
            blockAccountAndCompensate(transaction,"Wrong OTP entered -transaction cancelled,"+"account blocked for security ");
            return maptoResponse(transaction);
        }
        log.info("OTP verified Successfully for transaction:{}",transactionId);
        redisTemplate.delete(otpKey);
        completeTransaction(transaction);
        return maptoResponse(transaction);
    }




    private void completeTransaction(Transaction transaction) {
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCompletedAt(LocalDateTime.now());
        transactionRepository.save(transaction);

        TransactionCompletedEvent event=new TransactionCompletedEvent();
        event.setAmount(transaction.getAmount());
        event.setDescription(transaction.getDescription());
        event.setSenderAccountNumber(transaction.getSenderAccountNumber());
        event.setReceiverAccountNumber(transaction.getReceiverAccountNumber());
        event.setTransactionId(transaction.getId());

        log.info("Transaction completed ans send event to Account service to credit amount to receiver");
        kafkaTemplate.send(TRANSACTION_COMPLETED_TOPIC,transaction.getId(),event);
        log.info("SAGA Complete - Transaction Comleted :{}",transaction.getId());
    }

    private void blockAccountAndCompensate(Transaction transaction, String reason) {
        //send event to account service to block account
        Map<String,Object> fraudEvent=new HashMap<>();
        fraudEvent.put("transactionId",transaction.getId());
        fraudEvent.put("accountNumber",transaction.getSenderAccountNumber());
        fraudEvent.put("reason",transaction.getFailureReason());
        fraudEvent.put("amount", transaction.getAmount());
        kafkaTemplate.send(FRAUD_DETECTED_TPIC,transaction.getSenderAccountNumber(),fraudEvent);
        log.warn("fraud.detected published- account {} will be blocked , kindly contact the bank",transaction.getSenderAccountNumber());

        //SAGA Compensaction - refund
        compensateTransaction(transaction, reason);

    }



    private void compensateTransaction(Transaction transaction, String reson) {
        log.warn("SAGA Compensaction -refunding: {} amount:{}",transaction.getSenderAccountNumber(),transaction.getAmount());

        //Money send back to the sender
        accountServiceClient.creditBalance(transaction.getSenderAccountNumber(), transaction.getAmount());
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason(reson+"- SAGA Compensaction Executed , amount refunded at"+LocalDateTime.now());
        transactionRepository.save(transaction);

        //send notification via notification serrvice
        Map<String,Object> refundEvent=new HashMap<>();
        refundEvent.put("transactionId", transaction.getId());
        refundEvent.put("senderAccountNumber", transaction.getSenderAccountNumber());
        refundEvent.put("reason", transaction.getFailureReason());
        refundEvent.put("amount", transaction.getAmount());

        kafkaTemplate.send(TRANSACTION_REFUNDED_TOPIC,transaction.getId(),refundEvent);
        log.info("SAGA Compensaction completed refunded to- transaction:{} amount:{}",transaction.getId(),transaction.getAmount());

    }

    public void processCleanResult(String transactionId){
        Transaction transaction=transactionRepository.findById(transactionId).orElseThrow(()-> new RuntimeException("Transaction not found with ID: "+transactionId));
        if(transaction.getStatus()!=TransactionStatus.PROCESSING){
                log.warn("Transaction {} not PROCESSING -skipping ",transactionId);
                return;
        }
        completeTransaction(transaction);
        
    }

    public TransactionResponse maptoResponse(Transaction transaction) {
        TransactionResponse response=new TransactionResponse();
        response.setId(transaction.getId());
        response.setSenderAccountNumber(transaction.getSenderAccountNumber()); 
        response.setReceiverAccountNumber(transaction.getReceiverAccountNumber());
        response.setAmount(transaction.getAmount());
        response.setTransactionType(transaction.getTransactionType());
        response.setTimestamp(transaction.getTimestamp());
        response.setStatus(transaction.getStatus());
        response.setDescription(transaction.getDescription());
        response.setReferenceNo(transaction.getReferenceNo());
        response.setCreatedAt(transaction.getCreatedAt());
        response.setCompletedAt(transaction.getCompletedAt());
        response.setFailureReason(transaction.getFailureReason());
        return response;
    }
}
