package com.example.coupon.service;

import com.example.coupon.domain.IssuedCoupon;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.IssuedCouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/*
    Redis를 통과한 요청만 DB에 저장
    재고 확인은 RedisCouponFacade가 진행
*/
@Service
@RequiredArgsConstructor
public class RedisCouponService {
    private final CouponRepository couponRepository;
    private final IssuedCouponRepository issuedCouponRepository;

    // 이력 저장과 발급 수 증가를 한 트랜잭션에 묶음 -> 하나 실패 시 전체 취소
    @Transactional
    public void save(Long couponId, Long userId) {
        issuedCouponRepository.save(new IssuedCoupon(couponId, userId));
        couponRepository.increaseIssuedQuantity(couponId);
    }
}
