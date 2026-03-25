package com.a103.backend.batch.listener;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.transaction.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SettlementSkipListener implements SkipListener<PaymentSummary, Transaction> {

    @Override
    public void onSkipInRead(Throwable t) {
        log.error("[정산 배치] 읽기 실패 skip - 사유: {}", t.getMessage());
    }

    @Override
    public void onSkipInProcess(PaymentSummary summary, Throwable t) {
        log.error("[정산 배치] 처리 실패 skip - storeId: {}, 사유: {}", summary.getStoreId(), t.getMessage());
    }

    @Override
    public void onSkipInWrite(Transaction transaction, Throwable t) {
        log.error("[정산 배치] 저장 실패 skip - storeId: {}, 사유: {}", transaction.getSenderId(), t.getMessage());
    }
}
