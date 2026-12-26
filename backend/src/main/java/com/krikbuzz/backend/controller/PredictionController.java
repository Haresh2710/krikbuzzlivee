
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.PredictionLeaderboardEntry;
import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.model.Prediction;
import com.krikbuzz.backend.service.PredictionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}/predictions")
@CrossOrigin(origins = {"http://localhost:5173", "https://krikbuzz-live-direct.vercel.app"})
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping
    public ResponseEntity<?> submitPrediction(
            @PathVariable String matchId,
            @Valid @RequestBody PredictionRequest request) {

        try {
            Prediction prediction =
                    predictionService.submitPrediction(matchId, request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(prediction);

        } catch (IllegalArgumentException exception) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("message", exception.getMessage()));
        }
    }

    @GetMapping
    public List<Prediction> getPredictions(
            @PathVariable String matchId) {

        return predictionService.getPredictions(matchId);
    }

    @GetMapping("/leaderboard")
    public List<PredictionLeaderboardEntry> getLeaderboard(
            @PathVariable String matchId) {

        return predictionService.getLeaderboard(matchId);
    }
}
