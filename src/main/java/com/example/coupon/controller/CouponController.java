package com.example.coupon.controller;

// import com.example.coupon.service.NoLockCouponService;
import com.example.coupon.service.PessimisticLockCouponService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/coupons")
@RequiredArgsConstructor
public class CouponController {

	private final PessimisticLockCouponService couponService;

	@PostMapping("/{couponId}/issue")
	@ResponseStatus(HttpStatus.CREATED)
	public void issue(@PathVariable Long couponId, @RequestParam Long userId) {
		couponService.issue(couponId, userId);
	}

}
