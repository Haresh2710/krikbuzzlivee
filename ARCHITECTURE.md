# Krikbuzz Live — System Architecture

## 1. Overview

Krikbuzz Live is a full-stack real-time cricket match application. It uses a React frontend, Spring Boot backend, MongoDB persistence, WebSocket communication, and Google Gemini AI.

## 2. High-Level Architecture

```text
                 USER / FAN
                     |
                     v
              REACT FRONTEND
                (Vite)
                     |
          +----------+----------+
          |                     |
          v                     v
       REST APIs           WebSocket
          |                     |
          v                     v
             SPRING BOOT BACKEND
                     |
       +-------------+-------------+
       |             |             |
       v             v             v
   Controllers   Services    WebSocket Hub
       |             |             |
       +-------------+-------------+
                     |
          +----------+----------+
          |                     |
          v                     v
      MONGODB               GEMINI API
       ATLAS                (AI Q&A)
```

## 3. Frontend Layer

**Technologies:** React, Vite, JavaScript, CSS.

Responsibilities:

- Display the live match scoreboard.
- Render ball-by-ball commentary.
- Allow fans to submit match predictions.
- Display the prediction leaderboard.
- Provide real-time fan chat.
- Send questions to Krikbuzz AI.
- Reconnect to WebSocket and synchronize missed deliveries.

## 4. Backend Layer

**Technologies:** Java 21, Spring Boot.

The backend is organized into:

| Package | Responsibility |
|---|---|
| `config` | WebSocket configuration |
| `controller` | REST API endpoints |
| `dto` | Request and response objects |
| `model` | MongoDB document models |
| `repository` | Database operations |
| `service` | Business logic and simulator |

### Main backend services

- **Ball Simulator:** Generates demo match deliveries and updates the scoreboard.
- **Prediction Service:** Stores predictions and calculates team vote totals.
- **Chat Service:** Persists chat messages and broadcasts them to connected users.
- **Gemini Service:** Sends match-related questions and scoreboard context to Google Gemini.

## 5. Real-Time Communication

The application uses Spring WebSocket with STOMP and SockJS.

Ball updates are broadcast to:

`/topic/matches/{matchId}/balls`

Fan chat updates are broadcast to:

`/topic/matches/{matchId}/chat`

The frontend subscribes to these topics and updates the interface when new events arrive.

### Reconnection and synchronization

1. The frontend establishes a WebSocket connection.
2. It subscribes to the match event topic.
3. Incoming ball events are processed using their sequence numbers.
4. After reconnection, the frontend requests events missed since its last received sequence.
5. Duplicate events are filtered to avoid repeated deliveries.

## 6. Database Design

MongoDB Atlas provides persistent storage.

Main collections:

| Collection | Purpose |
|---|---|
| `matches` | Current match state and scoreboard |
| `balls` | Ball-by-ball event history |
| `predictions` | Fan winner predictions |
| `chat_messages` | Fan chat history |

## 7. AI Integration

Google Gemini powers the Ask Krikbuzz AI feature.

The backend:

1. Receives a fan's question.
2. Retrieves the current match state from MongoDB.
3. Collects recent ball commentary as additional context.
4. Sends the question and match context to Gemini.
5. Returns the generated answer to the frontend.

The current scoreboard is treated as the authoritative source for match statistics.

## 8. API Overview

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/matches/{matchId}` | Get match information |
| GET | `/api/matches/{matchId}/balls` | Get ball history |
| POST | `/api/matches/{matchId}/predictions` | Submit a prediction |
| GET | `/api/matches/{matchId}/predictions` | Get predictions |
| GET | `/api/matches/{matchId}/predictions/leaderboard` | Get leaderboard |
| GET | `/api/matches/{matchId}/chat` | Get chat history |
| POST | `/api/matches/{matchId}/chat` | Send a chat message |
| POST | `/api/matches/{matchId}/ask` | Ask Krikbuzz AI |
| GET | `/actuator/health` | Backend health check |

## 9. Deployment Architecture

- **Frontend:** Vercel
- **Backend:** Render
- **Database:** MongoDB Atlas
- **AI Provider:** Google Gemini API

Environment variables are used to configure database credentials, AI credentials, and the frontend backend URL.

## 10. Future Improvements

- User authentication and role-based access.
- Secure prediction ownership and validation.
- AI-powered commentary generation.
- Chat moderation and rate limiting.
- Multiple live matches.
- Advanced player statistics and match analytics.
- Automated testing and monitoring.

---

**Project:** Krikbuzz Live  
**Author:** Haresh S.  
**Repository:** https://github.com/Haresh2710/krikbuzzlivee  
**Live Demo:** https://krikbuzz-live-direct.vercel.app
