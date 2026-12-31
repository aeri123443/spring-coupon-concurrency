// 충돌하면 다시 시도하는 클래스 
// Facade는 "앞에 나서서 호출을 받아 주는 클래스"를 부르는 이름입니다.
package com.example.coupon.service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OptimisticLockCouponFacade {
    
    private static final int MAX_RETRY = 50; // 무한반복 방지

    private final OptimisticLockCouponService couponService;

    // 재시도 횟수 측정용
    // AtomicInteger는 여러 스레드가 동시에 더해도 정확함
    @Getter
    private final AtomicInteger retryCount = new AtomicInteger();

    public void issue(Long couponId, Long userId) throws InterruptedException {
        // 가운데 조건이 비어 있으면 return이나 throw까지 반복
        for (int retry=0; ; retry++){
            try {
                couponService.issue(couponId, userId); // 시도할 때마다 새 트랜잭션
                return; // 성공하면 끝!
            } catch (ObjectOptimisticLockingFailureException e){ // 버전 충돌
                if (retry >= MAX_RETRY) {
                    throw e; // 한도를 넘으면 포기
                }
                retryCount.incrementAndGet();
                // 10~49ms 중 무작위로 sleep. 같은 시간 쉬면 다시 동시에 부딪히기 때문
                Thread.sleep(ThreadLocalRandom.current().nextInt(10, 50));
            }
        }   
    }
}   
