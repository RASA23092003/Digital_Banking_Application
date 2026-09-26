package com.banking.account_service.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.stereotype.Service;

import com.banking.account_service.dto.AccountResponse;
import com.banking.account_service.dto.CreateAccountRequest;
import com.banking.account_service.entity.Account;
import com.banking.account_service.entity.AccountStatus;
import com.banking.account_service.repository.AccountRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Transactional 
@RequiredArgsConstructor 
@Slf4j 
public class AccountService {
    public final AccountRepository accountRepository;
    public final SecureRandom random = new SecureRandom();
    private final ReentrantLock lock = new ReentrantLock();

    public AccountResponse createAccount(CreateAccountRequest request) {
        // Logic to create the account
        
        Optional<Account> emailAccount=accountRepository.findByEmail(request.getEmail());
        if(emailAccount.isPresent()) {
            throw new IllegalArgumentException("Account with email " + request.getEmail() + " already exists.");
        }   
        Account account = new Account();
        account.setEmail(request.getEmail());
        account.setAccountHolderName(request.getAccountHolderName());
        account.setAccountNumber(request.getAccountNumber());
        account.setAccountType(request.getAccountType());
        account.setBalance(request.getInitialDeposit());
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setPhoneNumber(request.getPhoneNumber());
        account.setDailyTransactionLimit(new BigDecimal("10000.0000"));
        accountRepository.save(account);
        log.info("Account created successfully: {}", account.getAccountNumber());
        return maptoRespinse(account);
    }

    public AccountResponse getAccount(String accountNumber) {
        // Logic to fetch the account by ID
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account with number " + accountNumber + " not found."));
        return maptoRespinse(account);
    }

    // block the account if suspicious activity is detected via kafka message from fraud detection service
    public void blockAccount(String accountNumber) {
        // Logic to block the account
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account with number " + accountNumber + " not found."));
        account.setAccountStatus(AccountStatus.BLOCKED);
        accountRepository.save(account);
        log.info("Account blocked successfully: {}", account.getAccountNumber());
    }

    //called by transaction service to detuct the amount from the account balance via kafka
    public void deductAmount(String accountNumber, double amount) {
        // Logic to deduct the amount from the account balance
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account with number " + accountNumber + " not found."));
        if(account.getAccountStatus() == AccountStatus.BLOCKED) {
            throw new IllegalArgumentException("Account " + accountNumber + " is blocked. Cannot deduct amount.");
        }
        if (account.getBalance().doubleValue() < amount) {
            throw new IllegalArgumentException("Insufficient balance in account " + accountNumber);
        }
        account.setBalance(account.getBalance().subtract(BigDecimal.valueOf(amount)));
        accountRepository.save(account);
        log.info("Amount deducted successfully from account: {}", account.getAccountNumber());
    }

    //called by transaction service to refund the amount to the account balance via kafka
    public void creditAmount(String accountNumber, double amount) {
        // Logic to credit the amount to the account balance
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account with number " + accountNumber + " not found."));
        if(account.getAccountStatus() == AccountStatus.BLOCKED) {
            throw new IllegalArgumentException("Account " + accountNumber + " is blocked. Cannot credit amount.");
        }
        account.setBalance(account.getBalance().add(BigDecimal.valueOf(amount)));
        accountRepository.save(account);
        log.info("Amount credited successfully to account: {}", account.getAccountNumber());
    }



    public AccountResponse maptoRespinse(Account account) {
        AccountResponse response = new AccountResponse();
        response.setId(account.getId());
        response.setAccountNumber(account.getAccountNumber());
        response.setAccountHolderName(account.getAccountHolderName());
        response.setEmail(account.getEmail());
        response.setPhoneNumber(account.getPhoneNumber());
        response.setBalance(account.getBalance());
        response.setAccountType(account.getAccountType());
        response.setAccountStatus(account.getAccountStatus());
        response.setDailyTransactionLimit(account.getDailyTransactionLimit());
        response.setCreatedAt(account.getCreatedAt());
        response.setUpdatedAt(account.getUpdatedAt());
        return response;
    }

    public String generateAccountNumber() {
        // Logic to generate a unique account number
        String accountNumber;
        do{
            long number = random.nextLong(1_000_000_000_000L);
            accountNumber=String.format("%012d",number);
        }while(accountRepository.existsByAccountNumber(accountNumber));
        return accountNumber;
    }
    
}
