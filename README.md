# Bank Transaction System

Spring Boot와 MySQL을 기반으로 구현한 **가상 금융거래 처리 미니프로젝트**입니다.

단순 CRUD 구현보다는 금융거래 처리 과정에서 중요한 **트랜잭션 원자성, 동시성 제어, 중복 요청 방지, 예외 처리 및 자동 테스트**를 직접 구현하고 검증하는 것을 목표로 했습니다.

---

## 1. 프로젝트 목표

금융거래 시스템에서는 단순히 계좌 잔액을 변경하는 것보다 다음과 같은 데이터 정합성 문제가 중요합니다.

- 계좌이체 도중 오류가 발생하면 일부 작업만 반영되지 않아야 함
- 동일 계좌에 여러 거래가 동시에 발생해도 잔액이 잘못 계산되지 않아야 함
- 네트워크 재시도 등으로 동일 이체 요청이 반복되어도 중복 송금되지 않아야 함
- 잘못된 거래 요청에 일관된 오류 응답을 제공해야 함
- 핵심 비즈니스 규칙을 자동 테스트할 수 있어야 함

본 프로젝트에서는 이러한 문제를 직접 재현하고 해결하는 방식으로 구현했습니다.

---

## 2. 기술 스택

### Backend
- Java 21
- Spring Boot 4.1.1
- Spring Web MVC
- Spring Data JPA
- Hibernate
- Gradle

### Database
- MySQL 8
- H2 Database - 테스트 전용

### Test
- JUnit 5
- Mockito
- Spring Boot Test

### Development Environment
- IntelliJ IDEA
- PowerShell 7
- Git / GitHub

---

## 3. 주요 기능

### 계좌
- 계좌 생성
- 계좌 조회
- 입금
- 출금
- 계좌별 거래내역 조회

### 계좌이체
- 출금 계좌 → 입금 계좌 자금 이동
- 출금·입금·거래내역 저장의 단일 트랜잭션 처리
- 잔액 부족 검증
- 자기 계좌 이체 방지

### 데이터 정합성
- `@Transactional` 기반 원자성 보장
- `PESSIMISTIC_WRITE` 기반 동시성 제어
- 계좌번호 기준 동일 Lock 순서 적용
- Idempotency Key 기반 중복 이체 방지
- DB Unique Constraint를 통한 중복 키 방어

### 예외 처리
- `@RestControllerAdvice` 기반 전역 예외 처리
- Validation 오류 및 비즈니스 예외를 일관된 JSON 형식으로 반환

---

## 4. 프로젝트 구조

```text
src
├─ main
│  ├─ java
│  │  └─ com.bankproject.transaction
│  │     ├─ account
│  │     ├─ transfer
│  │     ├─ transaction
│  │     └─ common
│  └─ resources
│     └─ application.properties
│
└─ test
   ├─ java
   │  └─ com.bankproject.transaction
   │     ├─ account
   │     └─ transfer
   └─ resources
      └─ application-test.properties
```

---

## 5. ERD

```mermaid
erDiagram
    ACCOUNTS {
        BIGINT id PK
        VARCHAR account_number UK
        VARCHAR owner_name
        DECIMAL balance
        DATETIME created_at
    }

    BANK_TRANSACTIONS {
        BIGINT id PK
        VARCHAR type
        VARCHAR from_account_number
        VARCHAR to_account_number
        DECIMAL amount
        VARCHAR status
        VARCHAR idempotency_key UK
        DECIMAL from_balance_after
        DECIMAL to_balance_after
        DATETIME created_at
    }
```

`bank_transactions`의 출금·입금 계좌번호는 현재 외래키가 아니라 거래 당시의 계좌번호를 문자열로 기록하는 구조입니다.

---

## 6. API

| Method | Endpoint | 설명 |
|---|---|---|
| GET | `/api/health` | 서버 상태 확인 |
| POST | `/api/accounts` | 계좌 생성 |
| GET | `/api/accounts/{accountNumber}` | 계좌 조회 |
| POST | `/api/accounts/{accountNumber}/deposit` | 입금 |
| POST | `/api/accounts/{accountNumber}/withdraw` | 출금 |
| GET | `/api/accounts/{accountNumber}/transactions` | 계좌 거래내역 조회 |
| POST | `/api/transfers` | 계좌이체 |

### 계좌 생성

```http
POST /api/accounts
Content-Type: application/json
```

```json
{
  "accountNumber": "1000000001",
  "ownerName": "홍길동"
}
```

### 입금

```http
POST /api/accounts/1000000001/deposit
Content-Type: application/json
```

```json
{
  "amount": 100000
}
```

### 계좌이체

계좌이체 요청에는 `Idempotency-Key` Header가 필요합니다.

```http
POST /api/transfers
Idempotency-Key: transfer-test-001
Content-Type: application/json
```

```json
{
  "fromAccountNumber": "1000000001",
  "toAccountNumber": "1000000003",
  "amount": 50000
}
```

첫 번째 요청:

```json
{
  "transactionId": 8,
  "fromAccountNumber": "1000000001",
  "toAccountNumber": "1000000003",
  "amount": 50000,
  "fromAccountBalance": 600000,
  "toAccountBalance": 1150000,
  "duplicate": false
}
```

동일한 `Idempotency-Key`를 사용하여 재요청하면 추가 이체 없이 기존 거래 결과를 반환합니다.

```json
{
  "transactionId": 8,
  "fromAccountNumber": "1000000001",
  "toAccountNumber": "1000000003",
  "amount": 50000,
  "fromAccountBalance": 600000,
  "toAccountBalance": 1150000,
  "duplicate": true
}
```

---

## 7. 트랜잭션 원자성 검증

계좌이체는 다음 작업을 하나의 `@Transactional` 범위에서 수행합니다.

```text
출금 계좌 잔액 감소
        ↓
입금 계좌 잔액 증가
        ↓
거래내역 저장
        ↓
COMMIT
```

개발 과정에서 계좌 잔액 변경 후 `flush()`를 호출하여 UPDATE SQL을 DB에 전달한 뒤 강제로 예외를 발생시키는 실험을 수행했습니다.

```text
잔액 변경
→ flush()
→ UPDATE SQL 실행
→ RuntimeException
→ ROLLBACK
```

예외 발생 이후 출금 계좌와 입금 계좌 모두 기존 잔액으로 복구되는 것을 확인했습니다.

해당 시나리오는 이후 Spring Boot + JPA + H2 기반 통합 테스트로 자동화했습니다.

---

## 8. 동시성 문제 재현 및 해결

### 문제 재현

잔액이 `100,000원`인 동일 계좌에 `80,000원` 출금 요청 두 건을 동시에 실행했습니다.

비관적 Lock 적용 전에는 두 요청이 모두 동일한 초기 잔액을 읽었습니다.

```text
Transaction A → 100,000원 조회
Transaction B → 100,000원 조회

A → 80,000원 출금 성공
B → 80,000원 출금 성공

최종 DB 잔액 → 20,000원
```

두 거래가 모두 성공했음에도 데이터에는 하나의 잔액 변경만 남는 **Lost Update 문제**를 재현했습니다.

### 해결

계좌 조회에:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

를 적용했습니다.

동일 조건으로 다시 테스트한 결과:

```text
첫 번째 요청
→ 80,000원 출금 성공
→ 잔액 20,000원

두 번째 요청
→ 첫 Transaction 종료까지 대기
→ 최신 잔액 20,000원 확인
→ 잔액 부족
→ HTTP 400
```

으로 변경되어 잔액 정합성이 유지되는 것을 확인했습니다.

실제 MySQL 환경에서 동시 요청을 발생시켜 검증했습니다.

---

## 9. Deadlock 위험 완화

계좌이체는 두 개의 계좌 Row에 Lock을 획득합니다.

예를 들어 다음 두 거래가 동시에 발생할 수 있습니다.

```text
A → B
B → A
```

각 거래가 서로 다른 순서로 Lock을 획득하면 Deadlock 가능성이 있기 때문에, 송금 방향과 관계없이 **계좌번호를 기준으로 항상 동일한 순서로 Lock을 획득**하도록 구현했습니다.

```text
작은 계좌번호 Lock
        ↓
큰 계좌번호 Lock
        ↓
실제 from / to 계좌 구분
        ↓
계좌이체 수행
```

---

## 10. Idempotency

네트워크 지연이나 클라이언트 재시도로 동일한 계좌이체 요청이 반복되는 상황을 고려했습니다.

클라이언트가 각 이체 요청에:

```text
Idempotency-Key
```

를 전달하도록 하고 처리 완료된 Key를 거래내역에 저장합니다.

### 검증 결과

첫 요청:

```text
Idempotency-Key = transfer-test-002

transactionId = 8
duplicate = false
```

동일 요청 재전송:

```text
transactionId = 8
duplicate = true
```

계좌 잔액은 두 번째 요청에서 추가로 변경되지 않았습니다.

따라서:

```text
HTTP 요청 2회
실제 금융거래 1회
거래내역 1건
```

으로 처리됩니다.

DB에도 `idempotency_key` Unique Constraint를 적용했습니다.

---

## 11. 예외 처리

`GlobalExceptionHandler`를 통해 비즈니스 오류를 일관된 응답 형식으로 반환합니다.

예:

```json
{
  "timestamp": "2026-09-01T09:28:10",
  "status": 400,
  "error": "Bad Request",
  "message": "잔액이 부족합니다.",
  "path": "/api/accounts/1000000002/withdraw"
}
```

주요 검증 대상:

- 잔액 부족
- 자기 계좌 이체
- 0원 이하 거래
- 중복 계좌번호
- 입력 Validation 오류

---

## 12. 테스트

JUnit 5와 Mockito를 활용해 주요 금융거래 규칙을 자동 검증합니다.

### Account 단위 테스트

- 정상 입금
- 정상 출금
- 잔액 부족 출금
- 0원 이하 거래 거절

### TransferService 단위 테스트

- 정상 계좌이체
- 잔액 부족
- 자기 계좌 이체 거절
- 동일 Idempotency Key 재요청 방지

### Transaction 통합 테스트

Spring Boot + JPA + H2 환경에서 거래 처리 중 예외 발생 시 전체 Rollback 여부를 검증합니다.

```bash
./gradlew clean test
```

최종 테스트 결과:

```text
10 tests
BUILD SUCCESSFUL
```

> 실제 서비스 DB는 MySQL을 사용하며, Rollback 자동 통합테스트는 격리된 H2 메모리 DB를 사용합니다. 동시성 문제 및 Pessimistic Lock은 실제 MySQL 환경에서 별도로 검증했습니다.

---

## 13. 실행 방법

### MySQL Database 생성

```sql
CREATE DATABASE bank_transaction_db;
```

### 환경변수 설정

DB 비밀번호는 소스코드에 직접 저장하지 않고 환경변수로 주입합니다.

```text
DB_PASSWORD=your_password
```

### Application 실행

Windows:

```powershell
.\gradlew bootRun
```

테스트:

```powershell
.\gradlew clean test
```

---

## 14. 구현 과정에서 학습한 점

이 프로젝트를 통해 단순 API 구현보다 금융거래에서 데이터 정합성을 유지하는 것이 중요하다는 점을 확인했습니다.

특히,

1. `@Transactional`을 사용하는 것과 실제 Rollback 동작을 검증하는 것은 다르다는 점
2. DB Transaction만으로 모든 동시성 문제가 자동 해결되는 것은 아니라는 점
3. 동시 요청을 직접 발생시켜 Lost Update를 재현한 후 Lock의 효과를 비교할 수 있다는 점
4. 여러 Row를 Lock할 때 획득 순서도 고려해야 한다는 점
5. 동일 API 요청이 재시도될 수 있으므로 Idempotency 설계가 필요하다는 점
6. 단위 테스트와 통합 테스트가 코드 변경 후 회귀 오류를 발견하는 데 유용하다는 점

을 직접 구현과 테스트를 통해 학습했습니다.

---

## 15. 프로젝트 범위

본 프로젝트는 실제 은행의 Core Banking System을 구현한 것이 아니라, **가상 금융거래를 통해 Transaction, Concurrency, Idempotency와 같은 서버 개발 핵심 개념을 학습하고 검증하기 위한 미니프로젝트**입니다.

인증/인가, 분산 시스템, 메시지 큐, 대규모 트래픽 처리 등은 현재 범위에 포함하지 않았습니다.