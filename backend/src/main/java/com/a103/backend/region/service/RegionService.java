package com.a103.backend.region.service;

import com.a103.backend.auth.service.AuthException;
import com.a103.backend.region.dto.response.RegionCodeResponse;
import com.a103.backend.region.entity.Region;
import com.a103.backend.region.repository.RegionRepository;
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

        Region region = regionRepository.findByProvinceAndCityCountyGu(parts[0], parts[1])
                .orElseThrow(AuthException::invalidAddress);

        return new RegionCodeResponse(region.getRegionId());
    }
}
