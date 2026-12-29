package com.dianli.dc.common;

import lombok.Getter;

/**
 * 业务异常：由 GlobalExceptionHandler 统一捕获并转换为 Result 返回
 */
@Getter
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码，如 1001 表示机位冲突 */
    private final Integer code;

    public BizException(Integer code, String msg) {
        super(msg);
        this.code = code;
    }

    public static BizException of(Integer code, String msg) {
        return new BizException(code, msg);
    }
}
