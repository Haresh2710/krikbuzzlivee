
package com.krikbuzz.backend.dto;

public class PredictionLeaderboardEntry {

    private String team;
    private long predictionCount;

    public PredictionLeaderboardEntry() {
    }

    public PredictionLeaderboardEntry(String team, long predictionCount) {
        this.team = team;
        this.predictionCount = predictionCount;
    }

    public String getTeam() {
        return team;
    }

    public long getPredictionCount() {
        return predictionCount;
    }

    public void setTeam(String team) {
        this.team = team;
    }

    public void setPredictionCount(long predictionCount) {
        this.predictionCount = predictionCount;
    }
}
