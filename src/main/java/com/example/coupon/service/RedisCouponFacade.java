package com.example.coupon.service;

import com.example.coupon.exception.CouponSoldOutException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/*
    opsForValue()는 일반 값을 다루는 명령 모음
*/
@Service
@RequiredArgsConstructor
public class RedisCouponFacade {
    
    private final StringRedisTemplate redisTemplate; // Redis 명령을 보내는 도구
    private final RedisCouponService couponService;

    // 발급 전, Redis에 재고 넣어두기
    // SET coupon:1:stock 100
    public void prepareStock(Long couponId, int quantity) {
        redisTemplate.opsForValue().set(stockKey(couponId), String.valueOf(quantity));
    }

    public void issue(Long couponId, Long userId){
        // 1. 재고를 1 빼고, 남은 수를 받음
        Long remaining = redisTemplate.opsForValue().decrement(stockKey(couponId));

        // 2. 음수면 소진
        if (remaining < 0){
            throw new CouponSoldOutException();
        }

        // 3. 통과한 요청만 DB에 저장
        couponService.save(couponId, userId);
    }

    // 쿠폰마다 다른 키를 쓴다
    private String stockKey(Long couponId) {
        return "coupon:" + couponId + ":stock";
    }
}
