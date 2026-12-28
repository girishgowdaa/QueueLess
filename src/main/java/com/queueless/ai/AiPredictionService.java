
package com.queueless.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.Map;

@Service
public class AiPredictionService {

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> predictWaitingTime(
            int peopleAhead,
            int serviceDuration,
            int busyLevel) {

        String url = "http://127.0.0.1:5000/predict";

        Map<String, Integer> requestBody = Map.of(
            "people_ahead", peopleAhead,
            "service_duration", serviceDuration,
            "busy_level", busyLevel
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Integer>> request =
                new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map<String, Object>> response =
                restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {}
                );

        return response.getBody();
    }
}
