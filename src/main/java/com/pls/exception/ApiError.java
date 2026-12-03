package com.pls.exception;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The single JSON error body of the API, The frontend reads these field names,
 * so they must not change. Created through the Builder pattern
 */
@JsonPropertyOrder({"timestamp", "status", "error", "message", "path", "fieldErrors"})
public final class ApiError {

    private final Instant timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final List<FieldErrorDetail> fieldErrors;

    private ApiError(Builder builder) {
        this.timestamp = builder.timestamp;
        this.status = builder.status.value();
        this.error = builder.status.getReasonPhrase();
        this.message = builder.message;
        this.path = builder.path;
        this.fieldErrors = List.copyOf(builder.fieldErrors);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public List<FieldErrorDetail> getFieldErrors() {
        return fieldErrors;
    }

    public record FieldErrorDetail(String field, String message) {
    }

    public static final class Builder {

        private Instant timestamp = Instant.now();
        private HttpStatus status;
        private String message;
        private String path;
        private final List<FieldErrorDetail> fieldErrors = new ArrayList<>();

        private Builder() {
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder status(HttpStatus status) {
            this.status = status;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder fieldError(String field, String message) {
            this.fieldErrors.add(new FieldErrorDetail(field, message));
            return this;
        }

        public ApiError build() {
            if (status == null) {
                throw new IllegalStateException("ApiError status is required");
            }
            if (message == null || message.isBlank()) {
                throw new IllegalStateException("ApiError message is required");
            }
            if (path == null || path.isBlank()) {
                throw new IllegalStateException("ApiError path is required");
            }
            return new ApiError(this);
        }
    }
}
