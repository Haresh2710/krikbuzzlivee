
package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.Prediction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PredictionRepository extends MongoRepository<Prediction, String> {

    List<Prediction> findByMatchId(String matchId);

    Optional<Prediction> findByMatchIdAndUserId(String matchId, String userId);

    long countByMatchIdAndPredictedWinner(String matchId, String predictedWinner);
}
