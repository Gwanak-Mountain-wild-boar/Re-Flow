package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.response.RegionDonationStatusItem;
import com.a103.backend.statistic.dto.response.RegionDonationStatusResponse;
import com.a103.backend.statistic.repository.StatisticsRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticService {

    private final StatisticsRepository statisticsRepository;

    public RegionDonationStatusResponse getRegionDonationStatus(Integer period) {
        validatePeriod(period);

        List<RegionDonationStatusItem> regions = statisticsRepository.findRegionDonationSummaries(String.valueOf(period))
                .stream()
                .map(this::toResponseItem)
                .toList();

        return new RegionDonationStatusResponse(regions);
    }

    private RegionDonationStatusItem toResponseItem(StatisticsRepository.RegionDonationSummaryProjection row) {
        return new RegionDonationStatusItem(
                String.format("%02d", row.getRegionId()),
                row.getSido(),
                row.getTotalAmount(),
                row.getBeneficiaryCount()
        );
    }

    private void validatePeriod(Integer period) {
        if (period == null) {
            throw new InvalidStatisticPeriodException();
        }

        String value = String.valueOf(period);
        if (value.length() != 6) {
            throw new InvalidStatisticPeriodException();
        }

        int month = Integer.parseInt(value.substring(4, 6));
        if (month < 1 || month > 12) {
            throw new InvalidStatisticPeriodException();
        }
    }
}
