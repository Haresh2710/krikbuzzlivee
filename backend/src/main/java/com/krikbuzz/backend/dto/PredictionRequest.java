
package com.krikbuzz.backend.dto;

import jakarta.validation.constraints.NotBlank;

public class PredictionRequest {

    @NotBlank
    private String userId;

    @NotBlank
    private String username;

    @NotBlank
    private String predictedWinner;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPredictedWinner() {
        return predictedWinner;
    }

    public void setPredictedWinner(String predictedWinner) {
        this.predictedWinner = predictedWinner;
    }
}
