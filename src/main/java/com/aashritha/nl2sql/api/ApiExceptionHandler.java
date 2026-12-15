package com.aashritha.nl2sql.api;

import com.aashritha.nl2sql.core.SqlExecutionException;
import com.aashritha.nl2sql.core.UnsafeSqlException;
import com.aashritha.nl2sql.model.ModelUnavailableException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(UnsafeSqlException.class)
    public ResponseEntity<Map<String, Object>> unsafeSql(UnsafeSqlException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "unsafe_sql");
        body.put("message", e.getMessage());
        if (e.getRejectedSql() != null) {
            body.put("rejectedSql", e.getRejectedSql());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(ModelUnavailableException.class)
    public ResponseEntity<Map<String, Object>> modelUnavailable(ModelUnavailableException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "model_unavailable", "message", e.getMessage()));
    }

    @ExceptionHandler(SqlExecutionException.class)
    public ResponseEntity<Map<String, Object>> execution(SqlExecutionException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "query_failed", "message", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "bad_request", "message", e.getMessage()));
    }
}
