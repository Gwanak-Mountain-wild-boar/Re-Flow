package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.response.RegionDonationDetailResponse;
import com.a103.backend.statistic.dto.response.RegionDonationStatusItem;
import com.a103.backend.statistic.dto.response.RegionDonationStatusResponse;
import com.a103.backend.statistic.dto.response.RegionDonationTrendItem;
import com.a103.backend.statistic.repository.StatisticsRepository;
import java.util.ArrayList;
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

    public RegionDonationDetailResponse getRegionDonationDetail(String regionCode) {
        Integer regionId = parseRegionCode(regionCode);
        StatisticsRepository.RegionDonationDetailProjection row =
                statisticsRepository.findRegionDonationDetail(regionId);

        if (row == null) {
            throw new InvalidStatisticPeriodException("해당 지역 정보를 찾을 수 없습니다.");
        }

        return new RegionDonationDetailResponse(
                String.valueOf(row.getRegionId()),
                row.getSido(),
                row.getSigungu(),
                row.getTotalAmount(),
                row.getDonationCount(),
                row.getBeneficiaryCount(),
                row.getStoreCount(),
                toTrendItems(statisticsRepository.findRegionDonationTrends(regionId))
        );
    }

    private RegionDonationStatusItem toResponseItem(StatisticsRepository.RegionDonationSummaryProjection row) {
        return new RegionDonationStatusItem(
                String.valueOf(row.getRegionId()),
                row.getSido(),
                row.getTotalAmount(),
                row.getBeneficiaryCount()
        );
    }

    private List<RegionDonationTrendItem> toTrendItems(List<StatisticsRepository.RegionDonationTrendProjection> rows) {
        List<RegionDonationTrendItem> items = new ArrayList<>();
        long cumulativeAmount = 0L;
        int cumulativeDonationCount = 0;
        int cumulativeStoreCount = 0;

        for (StatisticsRepository.RegionDonationTrendProjection row : rows) {
            cumulativeAmount += row.getDonationAmount();
            cumulativeDonationCount += row.getDonationCount();
            cumulativeStoreCount = Math.max(cumulativeStoreCount, row.getStoreCount());

            items.add(new RegionDonationTrendItem(
                    Integer.valueOf(row.getPeriod()),
                    cumulativeAmount,
                    cumulativeDonationCount,
                    cumulativeStoreCount
            ));
        }

        return items;
    }

    private Integer parseRegionCode(String regionCode) {
        if (regionCode == null || regionCode.isBlank()) {
            throw new InvalidStatisticPeriodException("regionCode는 필수입니다.");
        }

        if (!regionCode.matches("^\\d{5}$")) {
            throw new InvalidStatisticPeriodException("regionCode는 5자리 숫자여야 합니다.");
        }

        try {
            return Integer.valueOf(regionCode);
        } catch (NumberFormatException exception) {
            throw new InvalidStatisticPeriodException("regionCode는 숫자여야 합니다.");
        }
    }

    private void validatePeriod(Integer period) {
        if (period == null) {
            throw new InvalidStatisticPeriodException("period는 필수입니다.");
        }

        String value = String.valueOf(period);
        if (value.length() != 6) {
            throw new InvalidStatisticPeriodException("period는 YYYYMM 형식이어야 합니다.");
        }

        int month = Integer.parseInt(value.substring(4, 6));
        if (month < 1 || month > 12) {
            throw new InvalidStatisticPeriodException("period의 월 정보가 올바르지 않습니다.");
        }
    }
}
