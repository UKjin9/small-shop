package com.example.shop.common.exception;

import com.example.shop.common.dto.res.ErrorResDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResDto> businessError(BusinessException error) {
        return ResponseEntity.status(error.getCode().getStatus()).body(new ErrorResDto(error.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResDto validationError(MethodArgumentNotValidException error) {
        var field = error.getBindingResult().getFieldError();
        return new ErrorResDto(field == null ? "입력값을 확인해 주세요." : field.getDefaultMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResDto> problem(ResponseStatusException error) {
        String message = error.getReason() == null ? "요청을 처리할 수 없습니다." : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(new ErrorResDto(message));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResDto invalidInput() {
        return new ErrorResDto("요청 형식과 숫자 입력값을 확인해 주세요.");
    }
}
