package com.isdox.back.clients.llm;

import com.isdox.back.clients.llm.config.LlmServiceConfig;
import com.isdox.back.clients.llm.dto.LlmRagRequestDTO;
import com.isdox.back.clients.llm.dto.LlmRagResponseDTO;
import com.isdox.back.clients.mock.MockServerManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@Slf4j
public class LlmServiceClient {

    private final RestClient restClient;
    private final LlmServiceConfig config;

    public LlmServiceClient(RestClient.Builder restClientBuilder, LlmServiceConfig config) {
        String baseUrl = config.isMockEnabled() ? MockServerManager.MOCK_SERVER_URL : config.getBaseUrl();
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.config = config;
    }

    public LlmRagResponseDTO askQuestion(LlmRagRequestDTO requestDTO) {
        log.info("Sending RAG prompt to LLM service for institution {}", requestDTO.getInstitutionId());

        return restClient.post()
                .uri(config.getLlmPath())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(requestDTO)
                .retrieve()
                .body(LlmRagResponseDTO.class);
    }
}
