Digital Banking System
A microservices-based Digital Banking System built using Java and Spring Boot, supporting secure banking operations, inter-account fund transfers, payment processing, real-time fraud detection, and transaction notifications.

🚀 Project Overview

The Digital Banking System is designed to simulate core banking operations using a microservices architecture.
The application consists of independent services responsible for account management, transaction processing, payments, and notifications.
It focuses on secure financial transactions, asynchronous communication, fault tolerance, and fraud detection.

🛠️ Technology Stack
Category	Technologies
Backend	Java, Spring Boot, Spring MVC
Architecture	Microservices
Security	Spring Security, JWT, OAuth2
Messaging	Apache Kafka
Caching	Redis
Database	MS SQL Server, MySQL
ORM	JPA, Hibernate
Frontend	JSP, jQuery
Payment Gateway	Razorpay
Containerization	Docker
Cloud	AWS EC2, Amazon ECR
Build Tool	Maven

🏗️ System Architecture
The application follows a microservices architecture with the following services:

Account Service
  Account creation and management.
  Account balance management.
  Account-related operations.
Transaction Service
  Inter-account fund transfers.
  Transaction history.
  Transaction status tracking.
  SAGA-based transaction coordination.
Payment Service
  Razorpay payment gateway integration.
  Payment initiation and status management.
  Payment verification.
Notification Service
  Transaction notifications.
  OTP verification notifications.
  Transaction status updates.
  
✨ Key Features
**1. Inter-Account Fund Transfers Using SAGA Pattern
**Implemented distributed transaction management using the SAGA pattern.
Coordinates fund transfers across banking services.
Supports compensating transactions when a transfer partially fails.
Handles refunds and transaction failure scenarios.
**2. Real-Time Fraud Detection Using Redis**
Implemented a Redis-based fraud detection mechanism.
Evaluates transactions based on configurable amount thresholds.
Compares transaction amounts against average transaction values.
Monitors transaction frequency within a one-minute window.
Routes suspicious transactions through OTP verification.
**3. Event-Driven Communication Using Kafka
**Implemented asynchronous communication between microservices.
Publishes transaction and payment events.
Processes transaction status and verification events.
Enables real-time notification workflows.
**4. Secure Authentication and Authorization
**Implemented Spring Security.
JWT-based authentication.
OAuth2 integration.
Secured REST APIs against unauthorized access.
**5. Payment Gateway Integration
**Integrated Razorpay for payment processing.
Handles payment initiation and verification.
Maintains payment status information.
**6. AWS Deployment
**Containerized application services using Docker.
Built and stored Docker images in Amazon ECR.
Deployed containerized services on AWS EC2.
📁 Project Structure
text
Digital-Banking-System/
│
├── account-service/
├── transaction-service/
├── payment-service/
|__ fraud-detection-service/
├── notification-service/
|__ api-gateway/
│
├── README.md
└── docker-compose.yml
