package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.coupon.domain.Coupon;
import com.example.coupon.exception.CouponSoldOutException;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.IssuedCouponRepository;
import com.example.coupon.service.RedisCouponFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RedisCouponFacadeTest {
    
    private static final int TOTAL_QUANTITY = 100;
    private static final int THREADS = 32;
    private static final int REQUESTS = 1000;

    @Autowired // spring이 관리하는 객체를 넣어줌
    private RedisCouponFacade couponFacade;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private IssuedCouponRepository issuedCouponRepository;

    @Test
    @DisplayName("Redis DECR을 쓰면 정확히 100장만 발급된다")
    void issuesExactlyWithRedis() throws InterruptedException {
        // [준비] 재고 100장인 쿠폰을 저장하고 id를 꺼낸다.
        Long couponId = couponRepository.save(new Coupon("선착순 쿠폰", TOTAL_QUANTITY)).getId();
        couponFacade.prepareStock(couponId, TOTAL_QUANTITY); // redis에 재고 100 넣기

        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(REQUESTS);

        // [실행] 요청 1000건 등록
        for (long i=1; i<=REQUESTS; i++){
            long userId = i;

            executor.submit(()->{
                try {
                    start.await(); // 출발 신호가 올 때까지 기다린다.
                    couponFacade.issue(couponId, userId);
                } catch (CouponSoldOutException e) {
                    // 재고가 없어서 거절된 것은 정상이므로 넘어간다.
                } catch (Exception e){
                    e.printStackTrace(); // 예상하지 못한 오류는 출력한다.
                } finally {
                    done.countDown(); // 성공 실패 무관 1 감소
                }
            });
        }

        start.countDown();
        done.await();
        executor.shutdown(); // 스레드 정리

        // [검증] 발급 이력의 행 수가 실제로 나간 쿠폰 수
        long issuedRows = issuedCouponRepository.countByCouponId(couponId);
        int issuedQuantity = couponRepository.findById(couponId).orElseThrow().getIssuedQuantity();
        System.out.printf("[Redis] 실제 발급=%d, issuedQuantity=%d%n", issuedRows, issuedQuantity);

        assertThat(issuedRows).isEqualTo(TOTAL_QUANTITY);           // 정확히 100장
        assertThat(issuedQuantity).isEqualTo(TOTAL_QUANTITY); // 숫자도 실제와 일치
    }
}
