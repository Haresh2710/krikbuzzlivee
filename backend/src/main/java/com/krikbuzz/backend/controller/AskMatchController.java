
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.GeminiService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
@CrossOrigin(origins = {"http://localhost:5173", "https://krikbuzz-live-direct.vercel.app"})
public class AskMatchController {

    private final GeminiService geminiService;
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;

    public AskMatchController(
            GeminiService geminiService,
            MatchRepository matchRepository,
            BallRepository ballRepository) {

        this.geminiService = geminiService;
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
    }

    @PostMapping
    public ResponseEntity<?> askQuestion(
            @PathVariable String matchId,
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Please enter a question."));
        }

        if (question.length() > 500) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Question must be under 500 characters."));
        }

        Match match = matchRepository.findById(matchId).orElse(null);

        if (match == null) {
            return ResponseEntity.notFound().build();
        }

        String currentTeam = match.getCurrentBattingTeam();

        int currentScore = match.getCurrentInnings() == 1
                ? match.getScoreA()
                : match.getScoreB();

        int currentWickets = match.getCurrentInnings() == 1
                ? match.getWicketsA()
                : match.getWicketsB();

        double currentOvers = match.getCurrentInnings() == 1
                ? match.getOversA()
                : match.getOversB();

        long latestSequence = ballRepository
                .findTopByMatchIdOrderBySequenceDesc(matchId)
                .map(Ball::getSequence)
                .orElse(0L);

        List<Ball> recentBalls = ballRepository
                .findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(
                        matchId,
                        Math.max(0, latestSequence - 12)
                );

        String recentCommentary = recentBalls.stream()
                .map(ball -> "Innings " + ball.getInnings()
                        + ", " + ball.getBattingTeam()
                        + ", " + ball.getOver() + "." + ball.getBall()
                        + ": " + ball.getCommentary())
                .collect(Collectors.joining("\n"));

        String matchContext = """
                Match: %s vs %s
                Match status: %s
                Current cycle: %d
                Current innings: %d
                Current batting team: %s
                Current score: %d/%d
                Overs: %.1f
                Recent deliveries (latest available):
                %s

                The scoreboard above is the authoritative current score.
                Recent deliveries are historical commentary and may include
                events from an earlier cycle. Do not use them to recalculate
                the current scoreboard.
                """.formatted(
                match.getTeamA(),
                match.getTeamB(),
                match.getStatus(),
                match.getCycleNumber(),
                match.getCurrentInnings(),
                currentTeam,
                currentScore,
                currentWickets,
                currentOvers,
                recentCommentary.isBlank()
                        ? "No recent deliveries available."
                        : recentCommentary
        );

                try {
            String answer = geminiService.askGemini(
                    question.trim(),
                    matchContext
            );

            return ResponseEntity.ok(Map.of(
                    "question", question,
                    "answer", answer
            ));

        } catch (Exception exception) {
            exception.printStackTrace();

            return ResponseEntity.internalServerError().body(
                    Map.of("error", "AI error: " + exception.getMessage())
            );
        }
    }
}
