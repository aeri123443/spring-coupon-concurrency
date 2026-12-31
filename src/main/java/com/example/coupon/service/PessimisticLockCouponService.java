package com.example.coupon.service;

import com.example.coupon.domain.Coupon;
import com.example.coupon.domain.IssuedCoupon;
import com.example.coupon.exception.CouponNotFoundException;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.IssuedCouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/*
    비관적 락을 사용한 발급
*/
@Service
@RequiredArgsConstructor
public class PessimisticLockCouponService {
    
    private final CouponRepository couponRepository;
    private final IssuedCouponRepository issuedCouponRepository;

    @Transactional // 트랜잭션이 끝나면 락도 함께 풀림.
    public void issue(Long couponId, Long userId){
        // 1. 잠그고 읽기
        // 다른 요청이 락을 걸었으면 대기
        Coupon coupon = couponRepository.findByIdForUpdate(couponId)
            .orElseThrow(() -> new CouponNotFoundException(couponId));
        
        // 2. 계산
        // 앞 요청의 저장이 끝난 최신 값으로 검사
        coupon.issue();

        // 3. 발급 이력 저장
		issuedCouponRepository.save(new IssuedCoupon(couponId, userId));
        
        // 4. 메서드가 끝나면 UPDATE → 커밋 → 잠금 해제
    }
}
