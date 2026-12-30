package com.example.coupon.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/*
    @Entity: 이 클래스가 DB 테이블과 연결된다는 표시. Prisma의 model IssuedCoupon에 해당. 테이블 이름은 issued_coupon이 된다.
    @Getter: Lombok이이 getUserId() 같은 메서드를 생성.
    @Id + IDENTITY: 기본 키. Prisma의 @id @default(autoincrement())
    @NoArgsConstructor: JPA는 조회할 때 빈 객체를 먼저 만들고 값을 채우므로 인자 없는 생성자가 필요. PROTECTED로 두면 다른 코드에서 실수로 빈 객체를 만드는 걸 방지 가능
*/
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IssuedCoupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long couponId;
    
    private Long userId;
    
    private LocalDateTime issuedAt;

    public IssuedCoupon(Long couponId, Long userId) {
        this.couponId = couponId;
        this.userId = userId;
        this.issuedAt = LocalDateTime.now();
    }
    
}
