package com.banking.paymentservice.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.tool.schema.UniqueConstraintSchemaUpdateStrategy;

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
@Data 
@Table(name="payments")
@AllArgsConstructor 
@NoArgsConstructor 

public class Payment {
    @Id 
    @GeneratedValue (strategy = GenerationType.UUID)
    private String id;

    
    private String razorpayPaymentId;
    private String razorpayOrderId;
    @Column(nullable= false)
    private String accountNumber;
    @Column(nullable= false)
    private String currency;
    @Column(nullable= false,precision = 15,scale = 2)
    private BigDecimal amount;

    @Enumerated (EnumType.STRING)
    private PaymentStatus status;
    private String description;
    private String failureReason;

    @CreationTimestamp 
    private LocalDateTime createdAt;

    @UpdateTimestamp 
    private LocalDateTime updatedAt;

}
