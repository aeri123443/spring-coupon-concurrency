package com.example.coupon.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.example.coupon.exception.CouponSoldOutException;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 조회 결과로 객체를 만들 때 필요
public class Coupon {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private int totalQuantity;

	private int issuedQuantity;

	public Coupon(String name, int totalQuantity) {
		this.name = name;
		this.totalQuantity = totalQuantity;
	}

	// 쿠폰 1장 발급. 총량 넘으면 CouponSoldOutException
	public void issue() {
		if (issuedQuantity >= totalQuantity) {
			throw new CouponSoldOutException();
		}
		issuedQuantity++;
	}
}
