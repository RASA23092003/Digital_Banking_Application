package com.banking.frauddetectionservice.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.bouncycastle.jcajce.provider.asymmetric.dsa.DSASigner.stdDSA;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.banking.frauddetectionservice.Client.AccountServiceClient;
import com.banking.frauddetectionservice.model.FraudCheckResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
@RequiredArgsConstructor 
public class FraudDetectionService {
    
    private  final AccountServiceClient accountServiceClient;

    @Value ("${fraud.max-transaction-per-minute}")
    private int maxtransactionPerMinute;
    @Value ("${fraud.suspecious-amount-multiplier}")
    private int suspiciousAmountMultiplier;
    @Value ("${fraud.max-balance-percentage}")
    private double maxBalancePercentage;

    private  static  final String VERIFICATION_REQUIRED_TOPIC="verification.required";
    private static  final String FRAUD_CHECK_CLEAN_RESULT_TOPIC="fraud.check.clean";

  
    private  final KafkaTemplate<String,Object> kafkaTemplate;
    private  final RedisTemplate<String,String> redisTemplate;

    public void checkTransaction(Map<String,Object> payload){
        try{
            String transactionId=(String)payload.get("transactionId");
            String accountNumber=(String)payload.get("senderAccountNumber");
            BigDecimal amount=new BigDecimal(payload.get("amount").toString());

            log.info("get balace from account:{}",accountNumber);
            //fetch senderBalance from account service
            BigDecimal balance=accountServiceClient.getBalance(accountNumber);

            log.info("Checking transaction:{}account:{} amount: {} balance: {}",transactionId,accountNumber,amount,balance);

            FraudCheckResult result=performFraudCheck(accountNumber,amount,balance);
            if(result.isFraud()){
                log.info("Suspesious activity detected need verification");
            // transaction service consume this suspecious and generate otp to notificaation service
                Map<String,Object> verificationEvent=new HashMap<>();
                verificationEvent.put("accountNumber", accountNumber);
                verificationEvent.put("transactionId",transactionId);
                verificationEvent.put("amount",amount);
                verificationEvent.put("reason", result.getReason());

                kafkaTemplate.send(VERIFICATION_REQUIRED_TOPIC,transactionId,verificationEvent);
            }
            else{
                //transaction is clean
                log.info("Transaction is no fraud and clean");
                Map<String,Object> transactionCleanEvent=new HashMap<>();
                transactionCleanEvent.put("accountNumber", accountNumber);
                transactionCleanEvent.put("transactionId",transactionId);
                transactionCleanEvent.put("amount",amount);
                transactionCleanEvent.put("isFraud",false);
                transactionCleanEvent.put("reason", null);
                
                kafkaTemplate.send(FRAUD_CHECK_CLEAN_RESULT_TOPIC,transactionId,transactionCleanEvent);
            }
    }
    catch(Exception e){
        log.error("Fraud Check failed for Transaction",e);
    }

    }

    private FraudCheckResult performFraudCheck(String accountNumber, BigDecimal amount, BigDecimal balance) {
        //pattern 1 velocity check(no of transaction in a minute)
        if(isVelocityExceeded(accountNumber)){
            return new FraudCheckResult("Too many transaction in 60 seconds "+"velicity limit exceeded",true);
        }
        if(isAmountSuspicious(accountNumber,amount)){
            return new FraudCheckResult("Unusual transaction amount "+"exceeds your average",true);
        }
        if(balance.compareTo(BigDecimal.ZERO)>0 && isBalanceCheckFailed(balance,amount)){
            return new FraudCheckResult("Transaction exceeds 90% balance",true);
        }
        return  new FraudCheckResult(null,false);
    }

    private boolean isBalanceCheckFailed(BigDecimal balance, BigDecimal amount) {
       BigDecimal maxAllowed=balance.multiply(BigDecimal.valueOf(maxBalancePercentage));
       log.info("Balance Percentage check ");
       return amount.compareTo(maxAllowed)>0;
    }

    private boolean isAmountSuspicious(String accountNumber, BigDecimal amount) {
        String avgKey="fraud:avg_amount";
        String avgVal =redisTemplate.opsForValue().get(avgKey);
        if(avgVal==null){
            redisTemplate.opsForValue().set(avgKey,amount.toString());
            return false;
        }
        BigDecimal avg=new BigDecimal(avgVal);
        BigDecimal threshold=avg.multiply(BigDecimal.valueOf(suspiciousAmountMultiplier));

        //update new average
        BigDecimal newAvg=avg.add(amount).divide(BigDecimal.valueOf(2),2,RoundingMode.HALF_UP);

        redisTemplate.opsForValue().set(avgKey,newAvg.toString());
        log.info("New average Threshold Calculated");
        return amount.compareTo(threshold)>0;
    }

    private boolean isVelocityExceeded(String accountNumber) {
        String key="fraud:velocity"+ accountNumber;
        Long count=redisTemplate.opsForValue().increment(key);

        if(count!=null && count==1){
            redisTemplate.expire(key,60,TimeUnit.SECONDS);
        }

        log.info("Velocity check completed - account: {} count: {}",accountNumber,count);
        return count!=null && count>maxtransactionPerMinute;
    }
    
}
