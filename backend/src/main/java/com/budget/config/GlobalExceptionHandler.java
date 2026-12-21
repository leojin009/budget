package com.budget.config;

import com.budget.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<?> handleDataIntegrity(DataIntegrityViolationException e) {
        Throwable root = e.getRootCause() != null ? e.getRootCause() : e;
        String detail = root.getMessage() != null ? root.getMessage() : "";
        if (detail.contains("Duplicate") || detail.contains("uk_code") || detail.contains("UNIQUE")) {
            return Result.fail(400, "编码已存在，请使用其他编码");
        }
        log.warn("DataIntegrityViolationException: {}", detail, e);
        return Result.fail(400, detail.isBlank() ? "数据约束冲突，请检查是否重复" : "数据保存失败：" + detail);
    }

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<?> handleRuntime(RuntimeException e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = "操作失败，请稍后重试";
        }
        log.warn("RuntimeException: {}", msg, e);
        return Result.fail(400, msg);
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<?> handleAccessDenied() {
        return Result.fail(403, "无权限");
    }

    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleBind(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
            .map(err -> err.getField() + ": " + err.getDefaultMessage())
            .reduce((a, b) -> a + "; " + b)
            .orElse("参数错误");
        return Result.fail(400, msg);
    }
}
