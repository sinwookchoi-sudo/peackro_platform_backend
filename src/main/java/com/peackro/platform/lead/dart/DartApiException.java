package com.peackro.platform.lead.dart;

/** OpenDART 호출 실패 (인증키 오류, 사용 한도 초과, 네트워크 오류 등). */
public class DartApiException extends RuntimeException {

    public DartApiException(String message) {
        super(message);
    }

    public DartApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
