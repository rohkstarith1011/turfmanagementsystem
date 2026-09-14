package com.crimsonlogic.turfmanagementsystem.ai;

import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.net.ConnectException;
import java.net.SocketTimeoutException;

@Component
public class OllamaClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String model;
    private final long timeoutMillis;

    @Autowired
    public OllamaClient(
            @Value("${ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${ollama.model:llama3.2:latest}") String model,
            @Value("${ollama.timeout:30000}") long timeoutMillis) {
        this(baseUrl, model, timeoutMillis, createDefaultRestTemplate(baseUrl, timeoutMillis));
    }

    public OllamaClient(
            String baseUrl,
            long timeoutMillis) {
        this(baseUrl, "llama3.2:latest", timeoutMillis);
    }

    public OllamaClient(
            String baseUrl,
            String model,
            long timeoutMillis,
            RestTemplate restTemplate) {
        this.baseUrl = baseUrl != null && !baseUrl.isBlank() ? baseUrl : "http://localhost:11434";
        this.model = model != null && !model.isBlank() ? model : "llama3.2:latest";
        this.timeoutMillis = timeoutMillis > 0 ? timeoutMillis : 30000;
        this.restTemplate = restTemplate;
    }

    private static RestTemplate createDefaultRestTemplate(String baseUrl, long timeoutMillis) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = (int) (timeoutMillis > 0 ? timeoutMillis : 30000);
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        RestTemplate template = new RestTemplate(factory);
        template.setUriTemplateHandler(new DefaultUriBuilderFactory(baseUrl));
        return template;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getModel() {
        return model;
    }

    public long getTimeoutMillis() {
        return timeoutMillis;
    }

    public RestTemplate getRestTemplate() {
        return restTemplate;
    }

    public String generate(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new IllegalArgumentException("Prompt cannot be null or empty");
        }

        OllamaRequest requestDto = new OllamaRequest(model, prompt);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        HttpEntity<OllamaRequest> entity = new HttpEntity<>(requestDto, headers);
        
        log.debug("Dispatching request to Ollama [model={}, promptLength={}]", model, prompt.length());

        try {
            ResponseEntity<OllamaResponse> response = restTemplate.postForEntity(
                    "/api/generate", entity, OllamaResponse.class);
                    
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String responseText = response.getBody().getResponse();
                if (responseText == null || responseText.trim().isEmpty()) {
                    log.warn("Ollama responded with 2xx status but empty response content");
                    throw new AiIntegrationException("Ollama returned empty response content");
                }
                log.debug("Received successful response from Ollama [responseLength={}]", responseText.length());
                return responseText;
            } else {
                log.warn("Ollama returned non-success HTTP status: {}", response.getStatusCode());
                throw new AiIntegrationException("Ollama returned non-success status: " + response.getStatusCode());
            }
        } catch (ResourceAccessException e) {
            Throwable cause = e.getCause();
            if (cause instanceof SocketTimeoutException) {
                log.error("Ollama request timed out after {}ms", timeoutMillis);
                throw new AiIntegrationException("Ollama request timed out after " + timeoutMillis + "ms", e);
            } else if (cause instanceof ConnectException) {
                log.error("Failed to connect to Ollama service at configured endpoint");
                throw new AiIntegrationException("Could not connect to Ollama service at configured endpoint", e);
            }
            log.error("Ollama resource access error: {}", e.getMessage());
            throw new AiIntegrationException("Ollama resource access failure: " + e.getMessage(), e);
        } catch (HttpStatusCodeException e) {
            log.error("Ollama service returned HTTP error status: {}", e.getStatusCode());
            throw new AiIntegrationException("Ollama server returned error status: " + e.getStatusCode(), e);
        } catch (RestClientException e) {
            log.error("Ollama communication failure: {}", e.getMessage());
            throw new AiIntegrationException("Failed to communicate with Ollama: " + e.getMessage(), e);
        }
    }
}
