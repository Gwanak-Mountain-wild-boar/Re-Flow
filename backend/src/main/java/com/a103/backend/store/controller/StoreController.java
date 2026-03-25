package com.a103.backend.store.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.store.dto.ExchangeHistoryItem;
import com.a103.backend.store.dto.PagedResponse;
import com.a103.backend.store.dto.PaymentHistoryItem;
import com.a103.backend.store.service.StoreService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/store")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @Operation(summary = "상점 결제 내역 목록 조회")
    @GetMapping("/history/payment")
    public ApiResponse<PagedResponse<PaymentHistoryItem>> getPaymentHistory(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(storeService.getPaymentHistory(request.getHeader("Authorization"), page, size));
    }

    @Operation(summary = "상점 환급 내역 목록 조회")
    @GetMapping("/history/exchange")
    public ApiResponse<PagedResponse<ExchangeHistoryItem>> getExchangeHistory(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(storeService.getExchangeHistory(request.getHeader("Authorization"), page, size));
    }
}
