package com.a103.backend.batch.listener;

import com.a103.backend.batch.dto.DistributionResult;
import com.a103.backend.region.entity.Region;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DistributionSkipListener implements SkipListener<Region, DistributionResult> {

    @Override
    public void onSkipInRead(Throwable t) {
        log.error("[분배 배치] 읽기 실패 skip - 사유: {}", t.getMessage());
    }

    @Override
    public void onSkipInProcess(Region region, Throwable t) {
        log.error("[분배 배치] 처리 실패 skip - regionId: {}, 사유: {}", region.getRegionId(), t.getMessage());
    }

    @Override
    public void onSkipInWrite(DistributionResult result, Throwable t) {
        log.error("[분배 배치] 저장 실패 skip - transactions: {}건, 사유: {}", result.transactions().size(), t.getMessage());
    }
}
