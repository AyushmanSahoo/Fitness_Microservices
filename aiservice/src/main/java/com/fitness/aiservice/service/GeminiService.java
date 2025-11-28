package com.fitness.aiservice.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.reactive.ClientHttpRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Service
//@RequiredArgsConstructor

public class GeminiService {
    private final WebClient webClient;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;
    @Value("${gemini.api.key}")
    private String geminiApiKey;

    public GeminiService(WebClient.Builder webClientBuilder){
            this.webClient=webClientBuilder.build();
    }
    public String getRecommndation(String details){
        Map<String,Object> requestBody=Map.of(
                "contents" ,new Object[]{
                        Map.of("parts",new Object[]{
                                Map.of("text",details)
                        })
                }
        );
        String response = webClient.post()
                .uri(geminiApiUrl.trim())
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", geminiApiKey)
                // Use BodyInserters.fromValue() to correctly handle the request body
                .body(BodyInserters.fromValue(requestBody)) // <-- THIS IS THE FIX
                .retrieve()
                .bodyToMono(String.class)
                .block();
        return response;
    }

}
