package com.a103.backend.charge.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChargeRequest {

    @NotNull
    private Integer accountId;

    @NotNull
    private Long amount;
}