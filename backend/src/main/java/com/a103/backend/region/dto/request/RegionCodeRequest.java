package com.a103.backend.region.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RegionCodeRequest(
        @NotBlank(message = "주소는 필수입니다.")
        String address
) {
}
