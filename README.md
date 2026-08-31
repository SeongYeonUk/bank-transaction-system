# Bank Transaction Processing System

은행 금융거래의 데이터 정합성과 안정성을 직접 구현하고 학습하기 위한 Spring Boot 기반 백엔드 미니 프로젝트입니다.

## Project Goals

- 계좌 및 잔액 관리
- 입금 / 출금 처리
- 계좌 간 이체 처리
- DB Transaction을 통한 금융거래 원자성 보장
- 비정상 거래 및 예외 처리
- 동시 거래 상황에서의 데이터 정합성 검증
- 중복 거래 방지
- 거래 이력 관리

## Tech Stack

- Java 21
- Spring Boot 4.1.1
- Spring Data JPA
- MySQL 8
- Gradle
- JUnit

## Planned Features

- Account Creation
- Account Inquiry
- Deposit
- Withdrawal
- Account Transfer
- Transaction History
- Transaction Rollback
- Concurrent Transaction Control
- Duplicate Transaction Prevention

## Development Status

- [x] Spring Boot project setup
- [x] MySQL connection
- [x] Basic server health check
- [ ] Account domain
- [ ] Deposit / Withdrawal
- [ ] Account transfer
- [ ] Transaction handling
- [ ] Concurrency control
- [ ] Testing