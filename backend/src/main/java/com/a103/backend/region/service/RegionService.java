package com.a103.backend.region.service;

import com.a103.backend.auth.service.AuthException;
import com.a103.backend.region.dto.response.RegionCodeResponse;
import com.a103.backend.region.dto.response.SidoListResponse;
import com.a103.backend.region.dto.response.SigunguItem;
import com.a103.backend.region.dto.response.SigunguListResponse;
import com.a103.backend.region.entity.Region;
import com.a103.backend.region.repository.RegionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegionService {
    private final RegionRepository regionRepository;

    public RegionCodeResponse findRegionCode(String address) {
        String normalized = address == null ? "" : address.trim().replaceAll("\\s+", " ");
        String[] parts = normalized.split(" ", 2);

        if (parts.length < 2) {
            throw AuthException.invalidAddress();
        }

        Region region = regionRepository.findBySidoAndSigungu(parts[0], parts[1])
                .orElseThrow(AuthException::invalidAddress);

        return new RegionCodeResponse(region.getRegionId());
    }

    public SidoListResponse getSidos() {
        return new SidoListResponse(regionRepository.findDistinctSidoNames());
    }

    public SigunguListResponse getSigungus(String sido) {
        if (sido == null || sido.isBlank()) {
            throw AuthException.invalidAddress();
        }

        List<SigunguItem> items = regionRepository.findBySidoOrderBySigungu(sido).stream()
                .map(region -> new SigunguItem(region.getRegionId(), region.getSigungu()))
                .toList();

        return new SigunguListResponse(sido, items);
    }
}
