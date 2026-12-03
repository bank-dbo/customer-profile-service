package ru.arman.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@Slf4j
public class RestClientTraceTestService {

    private final RestClient restClient;

    public RestClientTraceTestService(RestClient restClient) {
        this.restClient = restClient;
    }

    public String callProfileEndpoint() {
        log.info("Calling tracing target");
        String response = restClient.get()
                .uri("http://localhost:8281/api/v1/test/tracing/target")
                .retrieve()
                .body(String.class);
        log.info("Tracing target response: {}", response);
        return response;
    }
}