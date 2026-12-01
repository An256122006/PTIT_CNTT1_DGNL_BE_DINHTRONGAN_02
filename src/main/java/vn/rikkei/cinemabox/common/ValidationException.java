package vn.rikkei.cinemabox.common;

import java.util.List;

/** Ném ra khi dữ liệu đầu vào sai quy tắc. GlobalExceptionHandler chuyển thành 400 VALIDATION_FAILED. */
public class ValidationException extends RuntimeException {

    private final List<ApiError.FieldViolation> details;

    public ValidationException(String message, List<ApiError.FieldViolation> details) {
        super(message);
        this.details = details;
    }

    public List<ApiError.FieldViolation> getDetails() {
        return details;
    }
}
