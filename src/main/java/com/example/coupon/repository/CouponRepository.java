package com.example.coupon.repository;

import java.util.Optional;

import com.example.coupon.domain.Coupon;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// SELECT * FROM coupon WHERE id = 1;             -- 그냥 읽기
// SELECT * FROM coupon WHERE id = 1 FOR UPDATE;  -- 잠그고 읽기
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    // 조회와 동시에 그 행을 잠근다 
    // 다른 트랜잭션이 이 메서드로 같은 행 조회 시, 잠금이 풀릴 때까지 기다림
    @Lock(LockModeType.PESSIMISTIC_WRITE) // 비관적 락. 쿼리 끝에 FOR UPDATE를 붙임
    @Query("select c from Coupon c where c.id = :id") // JPQL 언어, 엔티티 Coupon 대상
    Optional<Coupon> findByIdForUpdate(@Param("id") Long id); // :id 자리에 메서드로 받은 값을 넣음
}
