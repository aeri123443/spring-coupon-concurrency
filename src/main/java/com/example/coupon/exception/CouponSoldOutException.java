package com.example.coupon.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class CouponSoldOutException extends RuntimeException{
    public CouponSoldOutException() {
        // 부모(RuntimeException)의 생성자를 호출해 오류 메시지를 넘김
        super("쿠폰 소진");
    }
}
