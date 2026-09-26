package com.banking.transactionservice.entity;

/*
PENDING->PROCESSING->COMPLETED
                    ->PENDING_VERIFICATION
                        ->COMPLETED
                        ->FLAGGED
                    ->FAILED
                    ->FLAGGED
 */
public enum TransactionStatus {
    PENDING,
    COMPLETED,
    FAILED,
    PROCESSING,
    FLAGGED,
    PENDING_VERIFICATION
}
