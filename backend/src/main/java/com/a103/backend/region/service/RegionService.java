package com.a103.backend.region.service;

import com.a103.backend.region.service.RegionException;
import com.a103.backend.region.dto.response.RegionCodeResponse;
import com.a103.backend.region.dto.response.RegionDonationDetailResponse;
import com.a103.backend.region.dto.response.RegionDonationStatusItem;
import com.a103.backend.region.dto.response.RegionDonationStatusResponse;
import com.a103.backend.region.dto.response.RegionDonationTrendItem;
import com.a103.backend.region.dto.response.SidoListResponse;
import com.a103.backend.region.dto.response.SigunguItem;
import com.a103.backend.region.dto.response.SigunguListResponse;
import com.a103.backend.region.entity.Region;
import com.a103.backend.region.repository.RegionRepository;

import java.util.ArrayList;
import java.util.List;

import com.a103.backend.statistic.repository.StatisticsRepository;
import com.a103.backend.statistic.service.InvalidStatisticPeriodException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegionService {
    private final RegionRepository regionRepository;
    private final StatisticsRepository statisticsRepository;

    public RegionCodeResponse findRegionCode(String address) {
        String normalized = address == null ? "" : address.trim().replaceAll("\\s+", " ");
        String[] parts = normalized.split(" ", 2);

        if (parts.length < 2) {
            throw RegionException.invalidAddress();
        }

        Region region = regionRepository.findBySidoAndSigungu(parts[0], parts[1])
                .orElseThrow(RegionException::invalidAddress);

        return new RegionCodeResponse(region.getRegionId());
    }

    public SidoListResponse getSidos() {
        return new SidoListResponse(regionRepository.findDistinctSidoNames());
    }

    public SigunguListResponse getSigungus(String sido) {
        if (sido == null || sido.isBlank()) {
            throw RegionException.invalidAddress();
        }

        List<Region> regions = regionRepository.findBySidoOrderBySigungu(sido);
        if (regions.isEmpty()) {
            throw RegionException.notFound();
        }

        List<SigunguItem> items = regions.stream()
                .map(region -> new SigunguItem(region.getRegionId(), region.getSigungu()))
                .toList();

        return new SigunguListResponse(sido, items);
    }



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
