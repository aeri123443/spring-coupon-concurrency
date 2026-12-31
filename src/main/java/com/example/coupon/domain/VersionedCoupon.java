// 기존 Coupon 클래스에서 버전을 더함
package com.example.coupon.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import com.example.coupon.exception.CouponSoldOutException;

@Entity
@Table(name="coupon")  // 테이블 이름을 직접 지정. 없으면 versioned_coupon이 된다.
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 조회 결과로 객체를 만들 때 필요
public class VersionedCoupon {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private int totalQuantity;

	private int issuedQuantity;

    @Version
    @ColumnDefault("0")
    private Long version;

	public VersionedCoupon(String name, int totalQuantity) {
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
