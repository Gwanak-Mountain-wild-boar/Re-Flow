package com.a103.backend.fds.service;

import com.a103.backend.fds.dto.request.FdsAnalyzeRequest;
import com.a103.backend.fds.dto.response.FdsAnalyzeResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class FdsService {
    private final RestTemplate restTemplate;

    @Value("${fds.api.url}")
    private String fdsApiUrl;

    public FdsAnalyzeResponse analyze(String period) {
        log.info("FDS 분석 요청 - period: {}", period);
        FdsAnalyzeRequest request = new FdsAnalyzeRequest(period);
        FdsAnalyzeResponse response = restTemplate.postForObject(
                fdsApiUrl + "/fds/batch/analyze",
                request,
                FdsAnalyzeResponse.class
        );
        log.info("FDS 분석 완료 - period: {}, analyzedCount: {}", period, response.analyzedCount());
        return response;
    }
}
