
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.repository.BallRepository;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/matches/{matchId}/balls")
@CrossOrigin(origins = {"http://localhost:5173", "https://krikbuzz-live-direct.vercel.app"})
public class BallController {

    private final BallRepository ballRepository;

    public BallController(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    // Get all balls for a match
    @GetMapping
    public List<Ball> getAllBalls(@PathVariable String matchId) {
        return ballRepository.findByMatchIdOrderBySequenceAsc(matchId);
    }

    // Recover missed balls after reconnection
    @GetMapping("/sync")
    public List<Ball> getMissedBalls(
            @PathVariable String matchId,
            @RequestParam(defaultValue = "0") long afterSequence) {

        return ballRepository
                .findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(
                        matchId, afterSequence);
    }
}
