
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;

import jakarta.annotation.PostConstruct;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class BallSimulator {

    private static final String MATCH_ID = "demo";
    private static final int MAX_WICKETS = 10;
    private static final int MAX_OVERS = 50;

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final SimpMessagingTemplate messagingTemplate;

    private long sequence = 0;

    public BallSimulator(
            BallRepository ballRepository,
            MatchRepository matchRepository,
            SimpMessagingTemplate messagingTemplate) {

        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @PostConstruct
    public void restoreState() {

        sequence = ballRepository
                .findTopByMatchIdOrderBySequenceDesc(MATCH_ID)
                .map(Ball::getSequence)
                .orElse(0L);

        Match match = matchRepository.findById(MATCH_ID).orElse(null);

        if (match == null) {
            System.out.println("Demo match not found.");
            return;
        }

        // Repair missing team names in older MongoDB documents.
        if (match.getTeamA() == null || match.getTeamA().isBlank()) {
            match.setTeamA("India");
        }

        if (match.getTeamB() == null || match.getTeamB().isBlank()) {
            match.setTeamB("Australia");
        }

        if (match.getCurrentInnings() != 1
                && match.getCurrentInnings() != 2) {
            match.setCurrentInnings(1);
        }

        updateCurrentBattingTeam(match);

        matchRepository.save(match);

        System.out.println(
                "Simulator restored | Sequence: " + sequence
                        + " | Innings: " + match.getCurrentInnings()
                        + " | Batting: " + match.getCurrentBattingTeam()
                        + " | Overs: " + getCurrentOvers(match)
        );
    }

    @Scheduled(fixedDelay = 2500)
    public void generateBall() {

        Match match = matchRepository.findById(MATCH_ID).orElse(null);

        if (match == null || !"LIVE".equals(match.getStatus())) {
            return;
        }

        // Ensure both teams are available.
        if (match.getTeamA() == null || match.getTeamA().isBlank()) {
            match.setTeamA("India");
        }

        if (match.getTeamB() == null || match.getTeamB().isBlank()) {
            match.setTeamB("Australia");
        }

        // Complete innings before generating another delivery.
        if (isInningsComplete(match)) {
            startNextInnings(match);

            if (!"LIVE".equals(match.getStatus())) {
                return;
            }
        }

        updateCurrentBattingTeam(match);

        boolean teamAIsBatting = match.getCurrentInnings() == 1;

        String battingTeam = match.getCurrentBattingTeam();

        // Restore the active innings' delivery position.
        double overs = getCurrentOvers(match);

int totalBalls = oversToBalls(overs);

int currentOver = totalBalls / 6;

int currentBall = (totalBalls % 6) + 1;

        // Generate legal cricket runs.
        int[] possibleRuns = {0, 1, 2, 3, 4, 6};

        int runs = possibleRuns[
                ThreadLocalRandom.current().nextInt(possibleRuns.length)
        ];

        int wickets = teamAIsBatting
                ? match.getWicketsA()
                : match.getWicketsB();

        boolean wicket = wickets < MAX_WICKETS
                && ThreadLocalRandom.current().nextInt(12) == 0;

        String commentary;

        if (wicket) {
            commentary = "OUT! The batter is dismissed!";
        } else if (runs == 4) {
            commentary = "FOUR! Brilliant boundary!";
        } else if (runs == 6) {
            commentary = "SIX! That's gone all the way!";
        } else {
            commentary = runs + " run(s) scored.";
        }

        // Global sequence continues across all innings and cycles.
        sequence++;

        Ball ball = new Ball(
                MATCH_ID,
                sequence,
                match.getCurrentInnings(),
                battingTeam,
                currentOver,
                currentBall,
                runs,
                wicket,
                commentary
        );

        // Save delivery.
        ballRepository.save(ball);

        // Update the appropriate team's score.
        if (teamAIsBatting) {

            match.setScoreA(match.getScoreA() + runs);

            if (wicket) {
                match.setWicketsA(
                        Math.min(match.getWicketsA() + 1, MAX_WICKETS)
                );
            }

            match.setOversA(ballsToOvers(totalBalls + 1));

        } else {

            match.setScoreB(match.getScoreB() + runs);

            if (wicket) {
                match.setWicketsB(
                        Math.min(match.getWicketsB() + 1, MAX_WICKETS)
                );
            }

            match.setOversB(ballsToOvers(totalBalls + 1));
        }

        matchRepository.save(match);

        // Broadcast delivery to connected fans.
        messagingTemplate.convertAndSend(
                "/topic/matches/demo/balls",
                ball
        );

        System.out.println(
                "Ball " + sequence
                        + " | Cycle " + match.getCycleNumber()
                        + " | Innings " + match.getCurrentInnings()
                        + " | " + battingTeam
                        + " | " + currentOver + "." + currentBall
                        + " | " + commentary
        );
    }

    

    private void updateCurrentBattingTeam(Match match) {

        if (match.getCurrentInnings() == 1) {
            match.setCurrentBattingTeam(match.getTeamA());
        } else {
            match.setCurrentBattingTeam(match.getTeamB());
        }
    }

   private double getCurrentOvers(Match match) {

    return match.getCurrentInnings() == 1
            ? match.getOversA()
            : match.getOversB();
}

private int oversToBalls(double overs) {

    int completedOvers = (int) overs;
    int ballsInCurrentOver = (int) Math.round(
            (overs - completedOvers) * 10
    );

    // Keep the ball count within a valid over.
    ballsInCurrentOver = Math.max(0, Math.min(6, ballsInCurrentOver));

    return completedOvers * 6 + ballsInCurrentOver;
}

private double ballsToOvers(int totalBalls) {

    return (totalBalls / 6)
            + (totalBalls % 6) / 10.0;
}

    private boolean isInningsComplete(Match match) {

        boolean teamAIsBatting = match.getCurrentInnings() == 1;

        int wickets = teamAIsBatting
                ? match.getWicketsA()
                : match.getWicketsB();

        double overs = getCurrentOvers(match);

        int completedBalls = oversToBalls(overs);

        return wickets >= MAX_WICKETS
                || completedBalls >= MAX_OVERS * 6;
    }

    private void startNextInnings(Match match) {

        if (match.getCurrentInnings() == 1) {

            // India finishes. Australia begins.
            match.setCurrentInnings(2);
            match.setCurrentBattingTeam(match.getTeamB());

            System.out.println(
                    match.getTeamA() + " innings completed. "
                            + match.getTeamB() + " starts batting."
            );

        } else {

            // Both innings are completed. Begin a new demo cycle.
            match.setCycleNumber(match.getCycleNumber() + 1);

            match.setScoreA(0);
            match.setWicketsA(0);
            match.setOversA(0.0);

            match.setScoreB(0);
            match.setWicketsB(0);
            match.setOversB(0.0);

            match.setCurrentInnings(1);
            match.setCurrentBattingTeam(match.getTeamA());

            System.out.println(
                    "Both innings completed. Starting cycle "
                            + match.getCycleNumber()
            );
        }

        matchRepository.save(match);
    }
}
