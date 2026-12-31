package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import com.example.coupon.domain.Coupon;
import com.example.coupon.exception.CouponSoldOutException;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.IssuedCouponRepository;
import com.example.coupon.service.NoLockCouponService;
import com.example.coupon.service.OptimisticLockCouponFacade;
import com.example.coupon.service.PessimisticLockCouponService;
import com.example.coupon.service.RedisCouponFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/*
    4가지 방식의 소요 시간 비교
*/
@SpringBootTest
class CouponPerformanceTest {
    private static final int TOTAL_QUANTITY = 100;
    private static final int THREADS = 32;
    private static final int REQUESTS = 1000;
    private static final int ROUNDS = 3;

    private static final String[] METHODS = {"락 없음", "비관적 락", "낙관적 락", "Redis"};

    @Autowired
    private NoLockCouponService noLockCouponService;

    @Autowired
    private PessimisticLockCouponService pessimisticLockCouponService;

    @Autowired
    private OptimisticLockCouponFacade optimisticLockFacade;

    @Autowired
    private RedisCouponFacade redisFacade;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private IssuedCouponRepository issuedCouponRepository;

    @Test
    @DisplayName("네 가지 방식의 소요 시간을 비교한다")
    void compareElapsedTime() throws InterruptedException {
        // 연습 실행
        // 처음은 준비 작업으로 느리기에 결과에서 제함 
        for (String method: METHODS) {
            measure("연습", method);
        }

        // 본 측정
        for (int round=1; round <= ROUNDS; round++){
            for (int i=0; i<METHODS.length; i++){
                String method = METHODS[(i+round)%METHODS.length];
                measure(round+"회차", method);
            }
        }
    }

    // 한 가지 방식으로 1000건을 처리 후 걸린 시간 출력
    private void measure(String label, String method) throws InterruptedException {
        // [준비] 매번 새 쿠폰을 만들어 이전 측정의 영향을 받지 x
        Long couponId = couponRepository.save(new Coupon("선착순 쿠폰", TOTAL_QUANTITY)).getId();
        redisFacade.prepareStock(couponId, TOTAL_QUANTITY);
        optimisticLockFacade.getRetryCount().set(0); // 재시도 횟수 초기화

        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(REQUESTS);
        AtomicInteger errors = new AtomicInteger();

        for (long i = 1; i <= REQUESTS; i++){
            long userId = i;

            executor.submit(() -> {
                try {
                    start.await();
                    issue(method, couponId, userId);
                } catch (CouponSoldOutException e) {
                    // 재고 소진은 정상적인 거절
                } catch (Exception e) {
                    errors.incrementAndGet();
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            });
        }
        
        // [측정] 출발 신호부터 1000건이 모두 끝날 때까지
        long startedAt = System.nanoTime();
        start.countDown();
        done.await();
        long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000; // 나노초 -> 밀리초
        executor.shutdown();

        long issuedRows = issuedCouponRepository.countByCouponId(couponId);
        System.out.printf("[%s] %s: 발급=%d, 소요=%dms, 재시도=%d, 오류=%d%n",
            label, method, issuedRows, elapsedMs, optimisticLockFacade.getRetryCount().get(), errors.get());

        // [검증] 정합성 확인
        assertThat(errors.get()).isZero();
        if (!method.equals("락 없음")) {
            assertThat(issuedRows).isEqualTo(TOTAL_QUANTITY);
        }
    }

    // 방식 이름에 맞는 서비스 호출
    private void issue(String method, Long couponId, Long userId) throws InterruptedException {
        switch (method) {
            case "락 없음" -> noLockCouponService.issue(couponId, userId);
            case "비관적 락" -> pessimisticLockCouponService.issue(couponId, userId);
            case "낙관적 락" -> optimisticLockFacade.issue(couponId, userId);
            case "Redis" -> redisFacade.issue(couponId, userId);
            default -> throw new IllegalArgumentException("알 수 없는 방식:" + method);
        }
    }
}
