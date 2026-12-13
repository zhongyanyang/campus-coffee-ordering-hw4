package edu.cqu.coffee.biz.order;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(BusinessException.class) public ResponseEntity<Models.ErrorBody> business(BusinessException e) {return ResponseEntity.status(e.status).body(new Models.ErrorBody(e.code,e.getMessage()));}
    @ExceptionHandler({MethodArgumentNotValidException.class,HttpMessageNotReadableException.class,MissingRequestHeaderException.class})
    public ResponseEntity<Models.ErrorBody> invalid(Exception e) {return ResponseEntity.badRequest().body(new Models.ErrorBody("BAD_REQUEST","请求参数无效，请检查规格、数量或18位付款码"));}
    @ExceptionHandler(Exception.class) public ResponseEntity<Models.ErrorBody> other(Exception e) {
        org.slf4j.LoggerFactory.getLogger(ApiErrors.class).error("请求处理异常 ({})",e.getClass().getSimpleName());
        return ResponseEntity.status(500).body(new Models.ErrorBody("INTERNAL_ERROR","服务暂不可用，请稍后重试"));
    }
}
