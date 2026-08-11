package com.example.macroai.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApiResponseTest {

    @Test
    void testSuccessWithData() {
        ApiResponse<String> response = ApiResponse.success("hello");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).isEqualTo("hello");
        assertThat(response.getError()).isNull();
        assertThat(response.getMeta()).isEqualTo(Map.of());
    }

    @Test
    void testSuccessWithPageMeta() {
        ApiResponse<List<String>> response = ApiResponse.success(List.of("a", "b"), new PageMeta(1, 10, 2));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getMeta()).isInstanceOf(PageMeta.class);
        PageMeta meta = (PageMeta) response.getMeta();
        assertThat(meta.getTotalPages()).isEqualTo(1);
        assertThat(meta.isHasNext()).isFalse();
    }

    @Test
    void testErrorWithoutDetails() {
        ApiResponse<Void> response = ApiResponse.error(ErrorCode.RESOURCE_NOT_FOUND, "not found");

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getData()).isNull();
        assertThat(response.getError().getCode()).isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(response.getError().getMessage()).isEqualTo("not found");
        assertThat(response.getError().getDetails()).isEmpty();
    }

    @Test
    void testErrorWithDetails() {
        List<ErrorDetail> details = List.of(new ErrorDetail("code", "invalid"));
        ApiResponse<Void> response = ApiResponse.error(ErrorCode.INVALID_PARAMETER, "bad", details);

        assertThat(response.getError().getDetails()).hasSize(1);
        assertThat(response.getError().getDetails().get(0).getField()).isEqualTo("code");
    }
}
