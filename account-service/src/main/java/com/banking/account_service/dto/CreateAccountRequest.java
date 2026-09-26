package com.banking.account_service.dto;

import java.math.BigDecimal;

import com.banking.account_service.entity.AccountType;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data 
@AllArgsConstructor 
@NoArgsConstructor 
public class CreateAccountRequest {
    @NotBlank (message = "Account number is required")
    private String accountNumber;

    @NotBlank (message = "Account Holder name is required")
    private String accountHolderName;
    @NotBlank (message = "Email is required")
    @Email (message = "Invalid email format")
    private String email;

    @NotBlank (message = "Phone number is required")
    private String phoneNumber;

    @NotNull (message = "Initial deposit cannot be null")
    @Positive (message = "Initial deposit must be a positive value")
    private BigDecimal initialDeposit;

    @NotNull (message = "Account type cannot be null")
    private AccountType accountType;
}
