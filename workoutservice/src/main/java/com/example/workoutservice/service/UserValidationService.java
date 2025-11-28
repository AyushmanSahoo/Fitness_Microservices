package com.example.workoutservice.service;// In workoutservice/src/main/java/com/example/workoutservice/service/UserValidationService.java

// ... imports
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Service
@RequiredArgsConstructor
public class UserValidationService {
    private final WebClient userServiceWebClient;
    // It's a good practice to use a logger instead of printStackTrace()
    private static final Logger log = LoggerFactory.getLogger(UserValidationService.class);

    public boolean validateUser(String userId){
        try {
            Boolean isValid = userServiceWebClient.get()
                    .uri("api/users/{userId}/validate", userId)
                    .retrieve()
                    .bodyToMono(Boolean.class)
                    .block();
            // The service could return null, so check for it
            return Boolean.TRUE.equals(isValid);

        } catch (WebClientResponseException e) {
            // Log the actual network error
            log.error("Error validating user with ID {}: {} - {}", userId, e.getStatusCode(), e.getResponseBodyAsString());

            // If the user service returns a 404 Not Found, it's a valid "false"
            if (e.getStatusCode().is4xxClientError()) {
                return false;
            }

            // For other errors (like 500s), throw a new exception
            throw new RuntimeException("Unable to validate user due to a service communication error.", e);
        }
    }
}