
package com.krikbuzz.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "matches")
public class Match {

    @Id
    private String id;

    private String teamA;
    private String teamB;

    // Team A innings
    private int scoreA;
    private int wicketsA;
    private double oversA;

    // Team B innings
    private int scoreB;
    private int wicketsB;
    private double oversB;

    // Current match state
    private int currentInnings;
    private String currentBattingTeam;
    private int cycleNumber;

    private String status;

    public Match() {
    }

    public Match(String id, String teamA, String teamB,
                 int scoreA, int wicketsA, double oversA,
                 String status) {

        this.id = id;
        this.teamA = teamA;
        this.teamB = teamB;
        this.scoreA = scoreA;
        this.wicketsA = wicketsA;
        this.oversA = oversA;
        this.status = status;

        this.scoreB = 0;
        this.wicketsB = 0;
        this.oversB = 0.0;

        this.currentInnings = 1;
        this.currentBattingTeam = teamA;
        this.cycleNumber = 1;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTeamA() { return teamA; }
    public void setTeamA(String teamA) { this.teamA = teamA; }

    public String getTeamB() { return teamB; }
    public void setTeamB(String teamB) { this.teamB = teamB; }

    public int getScoreA() { return scoreA; }
    public void setScoreA(int scoreA) { this.scoreA = scoreA; }

    public int getWicketsA() { return wicketsA; }
    public void setWicketsA(int wicketsA) { this.wicketsA = wicketsA; }

    public double getOversA() { return oversA; }
    public void setOversA(double oversA) { this.oversA = oversA; }

    public int getScoreB() { return scoreB; }
    public void setScoreB(int scoreB) { this.scoreB = scoreB; }

    public int getWicketsB() { return wicketsB; }
    public void setWicketsB(int wicketsB) { this.wicketsB = wicketsB; }

    public double getOversB() { return oversB; }
    public void setOversB(double oversB) { this.oversB = oversB; }

    public int getCurrentInnings() { return currentInnings; }
    public void setCurrentInnings(int currentInnings) {
        this.currentInnings = currentInnings;
    }

    public String getCurrentBattingTeam() { return currentBattingTeam; }
    public void setCurrentBattingTeam(String currentBattingTeam) {
        this.currentBattingTeam = currentBattingTeam;
    }

    public int getCycleNumber() { return cycleNumber; }
    public void setCycleNumber(int cycleNumber) {
        this.cycleNumber = cycleNumber;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
