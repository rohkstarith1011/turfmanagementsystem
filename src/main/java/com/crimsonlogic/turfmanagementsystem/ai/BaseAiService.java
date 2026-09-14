package com.crimsonlogic.turfmanagementsystem.ai;

import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseAiService {

    private static final Logger log = LoggerFactory.getLogger(BaseAiService.class);

    protected final OllamaClient ollamaClient;
    protected final ObjectMapper objectMapper;

    protected BaseAiService(OllamaClient ollamaClient, ObjectMapper objectMapper) {
        this.ollamaClient = ollamaClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Executes an AI prompt and attempts to parse the expected JSON response.
     */
    protected <T> T executePrompt(String prompt, Class<T> responseType) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new IllegalArgumentException("Prompt cannot be null or empty");
        }

        String rawResponse = ollamaClient.generate(prompt);
        if (rawResponse == null || rawResponse.trim().isEmpty()) {
            log.warn("Ollama returned null or empty response body");
            throw new AiIntegrationException("AI service returned empty response");
        }
        
        try {
            String cleanedJson = cleanJsonResponse(rawResponse);
            if (cleanedJson.isEmpty()) {
                log.warn("AI response contained no extractable JSON");
                throw new AiIntegrationException("AI response contains no valid JSON content");
            }
            T parsed = objectMapper.readValue(cleanedJson, responseType);
            if (parsed == null) {
                log.warn("Jackson objectMapper parsed response to null for type {}", responseType.getSimpleName());
                throw new AiIntegrationException("Parsed AI response resulted in null object");
            }
            log.debug("Successfully parsed AI response into {}", responseType.getSimpleName());
            return parsed;
        } catch (JsonProcessingException e) {
            log.warn("Failed to parse AI response into {}: {}", responseType.getSimpleName(), e.getMessage());
            throw new AiIntegrationException("Failed to parse AI response into structured format: " + e.getMessage(), e);
        }
    }

    /**
     * Robustly extracts JSON payload from raw AI output, handling:
     * - Markdown code fences (```json ... ``` or ``` ... ```) with optional preambles/postambles
     * - Direct JSON objects ({ ... }) or arrays ([ ... ])
     */
    protected String cleanJsonResponse(String rawResponse) {
        if (rawResponse == null) return "";
        
        String cleaned = rawResponse.trim();
        
        // 1. Check for ```json ... ``` code fence
        int jsonFenceStart = cleaned.indexOf("```json");
        if (jsonFenceStart != -1) {
            int contentStart = jsonFenceStart + 7;
            int jsonFenceEnd = cleaned.indexOf("```", contentStart);
            if (jsonFenceEnd != -1) {
                return cleaned.substring(contentStart, jsonFenceEnd).trim();
            } else {
                return cleaned.substring(contentStart).trim();
            }
        }

        // 2. Check for generic ``` ... ``` code fence
        int genericFenceStart = cleaned.indexOf("```");
        if (genericFenceStart != -1) {
            int contentStart = genericFenceStart + 3;
            int genericFenceEnd = cleaned.indexOf("```", contentStart);
            if (genericFenceEnd != -1) {
                return cleaned.substring(contentStart, genericFenceEnd).trim();
            } else {
                return cleaned.substring(contentStart).trim();
            }
        }
        
        // 3. Check for outer JSON array or object (whichever appears first)
        int firstBrace = cleaned.indexOf('{');
        int lastBrace = cleaned.lastIndexOf('}');
        int firstBracket = cleaned.indexOf('[');
        int lastBracket = cleaned.lastIndexOf(']');

        if (firstBracket != -1 && lastBracket != -1 && lastBracket > firstBracket
                && (firstBrace == -1 || firstBracket < firstBrace)) {
            return cleaned.substring(firstBracket, lastBracket + 1).trim();
        }

        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            return cleaned.substring(firstBrace, lastBrace + 1).trim();
        }
        
        return cleaned;
    }
}
