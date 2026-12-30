package com.example.coupon.repository;

import com.example.coupon.domain.IssuedCoupon;
import org.springframework.data.jpa.repository.JpaRepository;

/*
    <IssuedCoupon, Long>: <다룰 엔티티, 그 엔티티의 PK 타입>
*/
public interface IssuedCouponRepository extends JpaRepository<IssuedCoupon, Long>{

    // Spring이 메서드 이름을 읽고 쿼리를 만든다: count(세기) + By(조건) + CouponId(필드 이름)
    // Prisma라면 issuedCoupon.count({ where: { couponId } })
    long countByCouponId(Long couponId);
}
