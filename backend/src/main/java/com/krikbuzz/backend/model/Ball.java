
package com.krikbuzz.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "balls")
public class Ball {

    @Id
    private String id;

    private String matchId;
    private long sequence;

    private int innings;
    private String battingTeam;

    private int over;
    private int ball;
    private int runs;
    private boolean wicket;

    private String commentary;
    private Instant timestamp;

    public Ball() {
    }

    public Ball(
            String matchId,
            long sequence,
            int innings,
            String battingTeam,
            int over,
            int ball,
            int runs,
            boolean wicket,
            String commentary) {

        this.matchId = matchId;
        this.sequence = sequence;
        this.innings = innings;
        this.battingTeam = battingTeam;
        this.over = over;
        this.ball = ball;
        this.runs = runs;
        this.wicket = wicket;
        this.commentary = commentary;
        this.timestamp = Instant.now();
    }

    public String getId() { return id; }
    public String getMatchId() { return matchId; }
    public long getSequence() { return sequence; }
    public int getInnings() { return innings; }
    public String getBattingTeam() { return battingTeam; }
    public int getOver() { return over; }
    public int getBall() { return ball; }
    public int getRuns() { return runs; }
    public boolean isWicket() { return wicket; }
    public String getCommentary() { return commentary; }
    public Instant getTimestamp() { return timestamp; }

    public void setId(String id) { this.id = id; }
}
