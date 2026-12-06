package com.rice.dada.exception;

import com.rice.dada.common.BaseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.List;

/** 全局异常处理。 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<BaseResponse<Void>> businessExceptionHandler(BusinessException exception) {
        int code = exception.getCode();
        int status;
        switch (code) {
            case 40100 :
                status = 401;
                break;
            case 40300 :
                status = 403;
                break;
            case 40400 :
                status = 404;
                break;
            case 40900 :
                status = 409;
                break;
            case 50100 :
                status = 501;
                break;
            default :
                status = 400;
        }
        String message = exception.getMessage();
        BaseResponse<Void> baseResponse = new BaseResponse<>(code, null, message);
        ResponseEntity<BaseResponse<Void>> responseEntity = ResponseEntity.status(status).body(baseResponse);
        return responseEntity;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponse<Void>> validationExceptionHandler(MethodArgumentNotValidException exception) {
        List<FieldError> fieldErrorList = exception.getBindingResult().getFieldErrors();
        String message = "参数错误";
        if (!fieldErrorList.isEmpty()) {
            FieldError fieldError = fieldErrorList.get(0);
            message = fieldError.getField() + ": " + fieldError.getDefaultMessage();
        }
        ResponseEntity<BaseResponse<Void>> responseEntity = badRequest(message);
        return responseEntity;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, HandlerMethodValidationException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<BaseResponse<Void>> malformedRequestExceptionHandler(Exception exception) {
        ResponseEntity<BaseResponse<Void>> responseEntity = badRequest("请求格式或参数错误");
        return responseEntity;
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<BaseResponse<Void>> duplicateKeyExceptionHandler(DuplicateKeyException exception) {
        BaseResponse<Void> baseResponse = new BaseResponse<>(40900, null, "账号或应用题目已存在");
        ResponseEntity<BaseResponse<Void>> responseEntity = ResponseEntity.status(409).body(baseResponse);
        return responseEntity;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponse<Void>> exceptionHandler(Exception exception) {
        log.error("Unhandled request error", exception);
        BaseResponse<Void> baseResponse = new BaseResponse<>(50000, null, "服务异常，请稍后重试");
        ResponseEntity<BaseResponse<Void>> responseEntity = ResponseEntity.internalServerError().body(baseResponse);
        return responseEntity;
    }

    private ResponseEntity<BaseResponse<Void>> badRequest(String message) {
        BaseResponse<Void> baseResponse = new BaseResponse<>(40000, null, message);
        ResponseEntity<BaseResponse<Void>> responseEntity = ResponseEntity.badRequest().body(baseResponse);
        return responseEntity;
    }
}
