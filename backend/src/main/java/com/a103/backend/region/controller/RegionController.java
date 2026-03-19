package com.a103.backend.region.controller;

import com.a103.backend.region.dto.request.RegionCodeRequest;
import com.a103.backend.region.dto.response.RegionCodeResponse;
import com.a103.backend.region.service.RegionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/regions")
@RequiredArgsConstructor
public class RegionController {
    private final RegionService regionService;

    @PostMapping("/code")
    public ResponseEntity<RegionCodeResponse> getRegionCode(@Valid @RequestBody RegionCodeRequest request) {
        return ResponseEntity.ok(regionService.findRegionCode(request.address()));
    }
}
