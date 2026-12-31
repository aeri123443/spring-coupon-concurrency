package com.example.coupon.repository;

import com.example.coupon.domain.VersionedCoupon;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersionedCouponRepository extends JpaRepository<VersionedCoupon, Long> {

}
