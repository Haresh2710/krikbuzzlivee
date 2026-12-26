
package com.krikbuzz.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "predictions")
public class Prediction {

    @Id
    private String id;

    private String matchId;
    private String userId;
    private String username;
    private String predictedWinner;
    private LocalDateTime createdAt;

    public Prediction() {
    }

    public Prediction(String matchId, String userId, String username,
                      String predictedWinner) {
        this.matchId = matchId;
        this.userId = userId;
        this.username = username;
        this.predictedWinner = predictedWinner;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getMatchId() {
        return matchId;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPredictedWinner() {
        return predictedWinner;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setMatchId(String matchId) {
        this.matchId = matchId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPredictedWinner(String predictedWinner) {
        this.predictedWinner = predictedWinner;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
