package com.rice.dada.common;

/** 接口响应工具类。 */
public final class ResultUtils {
    private ResultUtils() {
    }

    public static <T> BaseResponse<T> success(T data) {
        return new BaseResponse<>(0, data, "ok");
    }
}
