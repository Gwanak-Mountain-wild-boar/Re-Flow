package com.a103.backend.blockchain.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;

@Configuration
public class Web3jConfig {

    @Value("${blockchain.rpc-url}")
    private String rpcUrl;

    @Value("${blockchain.admin-private-key}")
    private String adminPrivateKey;

    @Bean
    public Web3j web3j() {
        return Web3j.build(new HttpService(rpcUrl));
    }

    @Bean
    public Credentials credentials() {
        if (adminPrivateKey != null && !adminPrivateKey.isBlank()) {
            return Credentials.create(adminPrivateKey);
        }
        throw new IllegalStateException("블록체인 관리자 프라이빗 키가 설정되지 않았습니다. (.env 파일을 확인하세요)");
    }
}
