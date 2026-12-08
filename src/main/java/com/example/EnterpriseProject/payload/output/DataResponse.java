package com.example.EnterpriseProject.payload.output;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Generic API response wrapper with typed payload data")
public class DataResponse<T> {

    @Schema(description = "Status code (0: success, non-zero: error)", example = "0")
    private Integer status;

    @Schema(description = "Descriptive response message", example = "Success")
    private String message;

    private T data;

    public static <T> DataResponse<T> ok(T data) {
        return DataResponse.<T>builder()
                .status(0)
                .message("Success")
                .data(data)
                .build();
    }

    public static <T> DataResponse<T> ok(String message, T data) {
        return DataResponse.<T>builder()
                .status(0)
                .message(message)
                .data(data)
                .build();
    }
}

