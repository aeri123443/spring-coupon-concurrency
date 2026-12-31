# 선착순 쿠폰 발급 동시성 제어 (Spring Boot)

재고 100장인 쿠폰에 1,000건의 요청이 동시에 들어올 때, 정확히 100장만 발급되도록 만드는 방법을 구현하고 비교하는 프로젝트입니다.

| 단계 | 상태 |
|---|---|
| 락 없음 (문제 재현) | 완료 |
| 비관적 락 | 완료 |
| 낙관적 락 + 재시도 | 예정 |
| Redis DECR | 예정 |

**기술 스택**: Java 21, Spring Boot 4.1, Spring Data JPA, MySQL 8.4, Redis 7.4, JUnit

## 구조

쿠폰 이벤트 하나가 `coupon`의 한 줄이고, 발급된 쿠폰 한 장이 `issued_coupon`의 한 줄입니다.

```mermaid
erDiagram
    coupon ||--o{ issued_coupon : "발급"
    coupon {
        bigint id PK
        varchar name
        int total_quantity "총수량 (100)"
        int issued_quantity "발급된 수"
    }
    issued_coupon {
        bigint id PK
        bigint coupon_id "쿠폰 id (FK 제약 없음)"
        bigint user_id
        datetime issued_at
    }
```

## 1. 문제 재현: 락 없음

### 발급 흐름

```mermaid
flowchart TD
    A[발급 요청] --> B[쿠폰 조회<br/>SELECT]
    B --> C{발급된 수 >= 총수량?}
    C -- 아니요 --> D[메모리에서 발급 수 +1]
    D --> E[발급 이력 저장<br/>INSERT]
    E --> F[발급 수 저장<br/>UPDATE]
    F --> G[커밋: 발급 성공]
    C -- 예 --> H[CouponSoldOutException]
    H --> I[롤백: 발급 거절]
```

요청을 하나씩 처리하면 정확히 100장에서 멈춥니다. 문제는 요청이 겹칠 때 생깁니다.

### 결과

재고 100장, 요청 1,000건, 스레드 32개로 3회 실행했습니다.

| 회차 | 실제 발급 수 | 초과 발급 | `issued_quantity` |
|---|---|---|---|
| 1 | **985장** | 885장 | 100 |
| 2 | **1,000장** | 900장 | 100 |
| 3 | **995장** | 895장 | 100 |

실제 발급 수는 `issued_coupon`의 행 수입니다. `issued_quantity`만 보면 정상처럼 보이기 때문에 발급 이력을 따로 세어 확인했습니다.

### 원인: 갱신 손실 (Lost Update)

발급 수를 읽고 다시 저장하기까지의 사이에 다른 요청이 같은 값을 읽습니다.

```mermaid
sequenceDiagram
    participant A as 요청 A
    participant DB as coupon.issued_quantity
    participant B as 요청 B
    Note over DB: 50
    A->>DB: 읽기
    DB-->>A: 50
    B->>DB: 읽기
    DB-->>B: 50
    Note over A: 메모리에서 50 + 1 = 51
    Note over B: 메모리에서 50 + 1 = 51
    A->>DB: 51 저장, 커밋
    Note over DB: 51
    B->>DB: 51 저장, 커밋
    Note over DB: 51 (52여야 함)
```

쿠폰은 2장 나갔지만 발급 수는 1만 늘었습니다. 발급 수가 실제보다 느리게 오르므로, 100장을 넘긴 뒤에도 재고 검사를 계속 통과합니다.

두 값이 달라지는 이유는 저장 방식이 다르기 때문입니다.

| | 발급 이력 (`issued_coupon`) | 발급 수 (`coupon.issued_quantity`) |
|---|---|---|
| 저장 방식 | `INSERT`: 새 줄 추가 | `UPDATE`: 같은 칸을 덮어씀 |
| 동시에 저장하면 | 모두 남음 | 마지막 값만 남음 |

### `@Transactional`로 막지 못한 이유

`@Transactional`은 발급 이력과 발급 수 저장을 **전부 성공 또는 전부 취소**로 묶어 줍니다. 하지만 일반 `SELECT`는 행을 잠그지 않으므로, 다른 트랜잭션이 같은 값을 읽는 것은 막지 못합니다.

### 배운 점

- **JPA 변경 감지**: 트랜잭션 안에서 조회한 엔티티를 수정하면 커밋할 때 `UPDATE`가 실행됩니다. 메모리의 값이 바뀐 시점과 DB에 반영되는 시점이 다르고, 그 사이에 다른 요청이 이전 값을 읽을 수 있습니다.
- **스레드는 요청을 겹치게 할 뿐, 근본 원인이 아닙니다.** 원인은 읽기, 계산, 쓰기가 하나의 원자적 작업이 아니라는 점입니다.
- **집계 값만으로는 정합성을 확인할 수 없습니다.** 발급 이력과 비교해야 문제가 드러납니다.

## 2. 해결: 비관적 락

충돌이 일어날 것으로 보고, 쿠폰을 **조회할 때부터 행을 잠그는** 방식입니다. 뒤에 온 요청은 앞 요청이 커밋하거나 롤백할 때까지 기다립니다.

### 바뀐 점

발급 로직은 그대로 두고, 쿠폰을 조회하는 메서드만 바꿨습니다.

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select c from Coupon c where c.id = :id")
Optional<Coupon> findByIdForUpdate(@Param("id") Long id);
```

`@Lock`을 붙이면 실행되는 SQL 끝에 `FOR UPDATE`가 추가됩니다.

### 해결 원리

```mermaid
sequenceDiagram
    participant A as 요청 A
    participant DB as coupon.issued_quantity
    participant B as 요청 B
    Note over DB: 50
    A->>DB: 잠그고 읽기 (FOR UPDATE)
    DB-->>A: 50
    B->>DB: 잠그고 읽기 (FOR UPDATE)
    Note over B: 잠금이 풀릴 때까지 대기
    Note over A: 메모리에서 50 + 1 = 51
    A->>DB: 51 저장, 커밋 (잠금 해제)
    Note over DB: 51
    DB-->>B: 51
    Note over B: 메모리에서 51 + 1 = 52
    B->>DB: 52 저장, 커밋 (잠금 해제)
    Note over DB: 52
```

B는 A의 저장이 끝난 뒤에 값을 읽으므로, 이전 값으로 계산하지 않습니다.

### 결과

락 없음과 같은 조건(재고 100장, 요청 1,000건, 스레드 32개)으로 3회 실행했습니다.

| 회차 | 실제 발급 수 | 초과 발급 | `issued_quantity` |
|---|---|---|---|
| 1 | **100장** | 0장 | 100 |
| 2 | **100장** | 0장 | 100 |
| 3 | **100장** | 0장 | 100 |

### 배운 점

- **잠금은 조회가 끝날 때가 아니라 트랜잭션이 끝날 때 풀립니다.** 그래서 조회부터 저장까지 하나의 `@Transactional`로 묶어야 합니다.
- **테이블 전체가 아니라 조회한 쿠폰의 행만 잠급니다.** 다른 쿠폰을 발급하는 요청은 기다리지 않습니다.
- **정합성을 얻는 대신 대기가 생깁니다.** 같은 쿠폰에 대한 요청은 한 번에 하나씩 처리되고, 기다리는 동안 DB 커넥션도 차지합니다.

## 실행 방법

Java 21과 Docker가 필요합니다.

```bash
docker compose up -d --wait
./gradlew test --rerun -i
```
