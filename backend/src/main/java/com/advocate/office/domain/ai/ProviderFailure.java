package com.advocate.office.domain.ai;

import org.springframework.http.HttpStatus;

final class ProviderFailure extends Exception {
    final String code;
    final HttpStatus status;
    final long delayMillis;
    final Integer inputTokens;
    final Integer outputTokens;

    ProviderFailure(String code, HttpStatus status, long delayMillis) {
        this(code, status, delayMillis, null, null);
    }

    ProviderFailure(String code, HttpStatus status, long delayMillis, Integer inputTokens, Integer outputTokens) {
        super(code);
        this.code = code;
        this.status = status;
        this.delayMillis = delayMillis;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
    }
}
