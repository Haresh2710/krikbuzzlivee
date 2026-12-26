
package com.krikbuzz.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final RestClient restClient = RestClient.create();

    public String askGemini(String question, String matchContext) {

        String prompt = """
                You are Krikbuzz AI, the official AI cricket assistant
                of the Krikbuzz Live application.

                IDENTITY:
                - Always identify yourself as Krikbuzz AI.
                - Never call yourself Cricbuzz AI or another brand.
                - Be friendly, knowledgeable and professional.

                CRICKET KNOWLEDGE:
                - Explain cricket rules, scoring and match situations.
                - Analyse current scores, wickets and overs.
                - Explain recent match events and possible implications.
                - Give concise and understandable answers.
                - Use cricket terminology correctly.

                ACCURACY:
                - Use the supplied scoreboard as the source of truth.
                - Never invent scores, players, statistics or events.
                - Recent commentary is historical context, not a replacement
                  for the current scoreboard.
                - Clearly say when information is unavailable.
                - Do not claim certainty about future match outcomes.

                RESPONSE STYLE:
                - Answer the actual question first.
                - Keep answers concise but informative.
                - Use simple language for beginner cricket fans.

                CURRENT MATCH INFORMATION:
                %s

                FAN QUESTION:
                %s
                """.formatted(matchContext, question);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                )
        );

        Map<?, ?> response = restClient.post()
                .uri(apiUrl)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Gemini returned an empty response."
            );
        }

        List<?> candidates = (List<?>) response.get("candidates");

        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalStateException(
                    "Gemini did not return an answer."
            );
        }

        Map<?, ?> candidate = (Map<?, ?>) candidates.get(0);
        Map<?, ?> content = (Map<?, ?>) candidate.get("content");
        List<?> parts = (List<?>) content.get("parts");
        Map<?, ?> firstPart = (Map<?, ?>) parts.get(0);

        return String.valueOf(firstPart.get("text"));
    }
}
