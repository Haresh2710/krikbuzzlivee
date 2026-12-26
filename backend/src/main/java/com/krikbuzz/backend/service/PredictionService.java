
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.PredictionLeaderboardEntry;
import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.model.Prediction;
import com.krikbuzz.backend.repository.PredictionRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;

    public PredictionService(PredictionRepository predictionRepository) {
        this.predictionRepository = predictionRepository;
    }

    public Prediction submitPrediction(
            String matchId,
            PredictionRequest request) {

        String userId = request.getUserId().trim();
        String username = request.getUsername().trim();
        String winner = request.getPredictedWinner().trim();

        if (predictionRepository
                .findByMatchIdAndUserId(matchId, userId)
                .isPresent()) {
            throw new IllegalArgumentException(
                    "You have already submitted a prediction for this match."
            );
        }

        Prediction prediction = new Prediction(
                matchId,
                userId,
                username,
                winner
        );

        return predictionRepository.save(prediction);
    }

    public List<Prediction> getPredictions(String matchId) {
        return predictionRepository.findByMatchId(matchId);
    }

    public List<PredictionLeaderboardEntry> getLeaderboard(String matchId) {

        Map<String, Long> counts = predictionRepository
                .findByMatchId(matchId)
                .stream()
                .collect(Collectors.groupingBy(
                        Prediction::getPredictedWinner,
                        Collectors.counting()
                ));

        return counts.entrySet()
                .stream()
                .map(entry -> new PredictionLeaderboardEntry(
                        entry.getKey(),
                        entry.getValue()
                ))
                .sorted((a, b) ->
                        Long.compare(
                                b.getPredictionCount(),
                                a.getPredictionCount()
                        ))
                .toList();
    }
}
