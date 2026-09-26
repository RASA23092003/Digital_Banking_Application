package com.banking.account_service.controller;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.banking.account_service.dto.AccountResponse;
import com.banking.account_service.dto.CreateAccountRequest;
import com.banking.account_service.service.AccountService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;




@RestController 
@RequestMapping ("/api/v1/accounts")
@RequiredArgsConstructor 
@Slf4j 
public class AccountController {

    @Autowired 
    private final AccountService accountService;

    @PostMapping("/create")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        log.info("Creating account: {}", request.getEmail() + " with initial deposit: " + request.getInitialDeposit() + " and account type: " + request.getAccountType());
        // Logic to create the account
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.createAccount(request));
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<AccountResponse> getByAccountNumber(@PathVariable String accountNumber) {
        log.info("Fetching account with number: {}", accountNumber);
        // Logic to fetch the account by number
        return ResponseEntity.status(HttpStatus.OK).body(accountService.getAccount(accountNumber));
    }

    @GetMapping("/{accountNumber}/balance")
    public ResponseEntity<BigDecimal> getBalance(@PathVariable String accountNumber) {
        log.info("Fetching balance for account: {}", accountNumber);
        // Logic to fetch the balance
        return ResponseEntity.status(HttpStatus.OK).body(accountService.getAccount(accountNumber).getBalance());
    }

    //called by fraud detection service to block the account if suspicious activity is detected
    @PutMapping("/{accountNumber}/block")
    public ResponseEntity<String> blockAccount(@PathVariable String accountNumber) {
        
        accountService.blockAccount(accountNumber);
        return ResponseEntity.status(HttpStatus.OK).body("Account blocked successfully");
    }
    

    /**
     SAGA 1 --default balance
     called by transaction-service to check if transfer initiated
     */

    @PutMapping("/{accountNumber}/deduct")
    public ResponseEntity<String> deductBalance(@PathVariable String accountNumber, @RequestParam BigDecimal amount) {
        log.info("Checking balance for account: {} with amount: {}", accountNumber, amount);
        // Logic to check if the account has sufficient balance
        accountService.deductAmount(accountNumber, amount.doubleValue());
        return ResponseEntity.status(HttpStatus.OK).body("Balance deducted Successfully");
    }

    /* 
    SAGA 4-- called by transaction-service to update balance after transfer is completed
    fraud detection - refund sender
    compensation transaction - debit the amount from sender and send  the amount to the receiver account
     */

    @PutMapping("/{accountNumber}/credit")
    public ResponseEntity<String> creditBalance(@PathVariable String accountNumber, @RequestParam BigDecimal amount) {
        log.info("Updating balance for account: {} with amount: {}", accountNumber, amount);
        // Logic to update the balance
        accountService.creditAmount(accountNumber, amount.doubleValue());
        return ResponseEntity.status(HttpStatus.OK).body("Balance credited successfully");
    }

}
