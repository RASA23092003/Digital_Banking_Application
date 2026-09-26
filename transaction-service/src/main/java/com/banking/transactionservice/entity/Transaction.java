package com.banking.transactionservice.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity 
@Table(name = "transactions")
@Data 
@AllArgsConstructor 
@NoArgsConstructor 
public class Transaction {
    
    @Id 
    @GeneratedValue (strategy= GenerationType.UUID)
    private String id;

    @Column (nullable = false)
    private String senderAccountNumber;
    @Column (nullable = false)
    private String receiverAccountNumber;
    @Column (nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    private LocalDateTime timestamp;
    @Column (nullable = false)
    @Enumerated (EnumType.STRING)
    private TransactionType transactionType;
    @Column (nullable = false)
    @Enumerated (EnumType.STRING)
    private TransactionStatus status;

    private String description;

    private String referenceNo;
    @CreationTimestamp 
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String failureReason;
}
