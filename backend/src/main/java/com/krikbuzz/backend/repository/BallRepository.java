
package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.Ball;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BallRepository extends MongoRepository<Ball, String> {

    List<Ball> findByMatchIdOrderBySequenceAsc(String matchId);

    List<Ball> findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(
            String matchId, long sequence);

    Optional<Ball> findTopByMatchIdOrderBySequenceDesc(String matchId);
    
}
