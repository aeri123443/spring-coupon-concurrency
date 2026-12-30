// 조회, 발급, 이력 저장을 순서대로 실행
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
    락이 없는 발급. 초과 발급을 재현하기 위해 일부러 남겨 둔다.

    @Service: Spring이 이 객체를 만들고 관리
    @RequiredArgsConstructor: final 필드를 받는 생성자를 Lombok이 만듦. Spring이 이 생성자로 Repository를 넣어 준다(DI).
*/

@Service
@RequiredArgsConstructor
public class NoLockCouponService {

	private final CouponRepository couponRepository;
	private final IssuedCouponRepository issuedCouponRepository;

	// 메서드 전체를 트랜잭션 하나로 묶음 -> 중간에 RuntimeException이 나면 전부 취소
	@Transactional 
	public void issue(Long couponId, Long userId){
		// 1. 읽기
		// 쿠폰 조회. 없으면 CouponNotFoundException
		// [문제] 여러 요청이 동시에 같은 issuedQuantity를 읽을 수 있음
		Coupon coupon = couponRepository.findById(couponId)
			.orElseThrow(() -> new CouponNotFoundException(couponId));
		
		// 2. 계산
		// 메모리에서 재고 확인 후 +1
		coupon.issue();

		// 3. 발급 이력 저장
		issuedCouponRepository.save(new IssuedCoupon(couponId, userId));

		// 4. 쓰기
		// 메서드가 끝나면 JPA가 coupon이 바뀐 것을 감지해 UPDATE를 보냄
		// -> 따라서 couponRepository.save(coupon)를 쓰지 x
	}
}