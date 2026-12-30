package com.example.coupon.service;

import com.example.coupon.exception.CouponNotFoundException;
import com.example.coupon.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NoLockCouponService {

	private final CouponRepository couponRepository;

	public void issue(Long couponId, Long userId) {
		couponRepository.findById(couponId)
			.orElseThrow(() -> new CouponNotFoundException(couponId));

		// TODO Step 2: 재고 확인 후 발급
		throw new UnsupportedOperationException("발급 로직은 아직 구현되지 않았습니다.");
	}

}
