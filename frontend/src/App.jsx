
import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import './App.css'

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'
const MATCH_ID = 'demo'
const BALLS_TOPIC = `/topic/matches/${MATCH_ID}/balls`

function getUniqueBalls(balls) {
  const unique = new Map()

  balls.forEach((ball) => {
    unique.set(ball.sequence, ball)
  })

  return Array.from(unique.values()).sort(
    (a, b) => b.sequence - a.sequence
  )
}

function formatOvers(overs) {
  if (overs === undefined || overs === null) return '0.0'

  const value = Number(overs)
  const wholeOvers = Math.floor(value)
  const balls = Math.round((value - wholeOvers) * 10)

  if (balls >= 6) {
    return `${wholeOvers + 1}.0`
  }

  return `${wholeOvers}.${balls}`
}

function App() {
  // Match state
  const [match, setMatch] = useState(null)
  const [balls, setBalls] = useState([])
  const [connection, setConnection] = useState('CONNECTING')
  const [error, setError] = useState('')

  // Prediction state
  const [username, setUsername] = useState('Haresh')
  const [predictedWinner, setPredictedWinner] = useState('India')
  const [leaderboard, setLeaderboard] = useState([])
  const [predictionMessage, setPredictionMessage] = useState('')
  const [predictionLoading, setPredictionLoading] = useState(false)
  const [hasPredicted, setHasPredicted] = useState(false)
  // Fan chat state
  const [chatMessages, setChatMessages] = useState([])
  const [chatInput, setChatInput] = useState('')
  const [chatSending, setChatSending] = useState(false)
  const [chatError, setChatError] = useState('')
    // Krikbuzz AI state
  const [aiQuestion, setAiQuestion] = useState('')
  const [aiAnswer, setAiAnswer] = useState('')
  const [aiLoading, setAiLoading] = useState(false)
  const [aiError, setAiError] = useState('')

  // Persistent demo user ID for this browser
  const [userId] = useState(() => {
    let id = localStorage.getItem('krikbuzz-user-id')

    if (!id) {
      id = crypto.randomUUID()
      localStorage.setItem('krikbuzz-user-id', id)
    }

    return id
  })

  // Live match and WebSocket functionality
  useEffect(() => {
    let active = true
    let lastSequence = 0

    function addBalls(newBalls) {
      if (!Array.isArray(newBalls) || newBalls.length === 0) return

      const highestSequence = Math.max(
        ...newBalls.map((ball) => Number(ball.sequence) || 0)
      )

      lastSequence = Math.max(lastSequence, highestSequence)

      setBalls((previousBalls) =>
        getUniqueBalls([...previousBalls, ...newBalls])
      )
    }

    async function loadMatch() {
      try {
        const response = await fetch(
          `${API_URL}/api/matches/${MATCH_ID}`
        )

        if (!response.ok) {
          throw new Error('Unable to load match details')
        }

        const data = await response.json()

        if (active) {
          setMatch(data)
          setError('')
        }
      } catch (err) {
        if (active) {
          setError(err.message)
        }
      }
    }

    async function loadBalls() {
      try {
        const response = await fetch(
          `${API_URL}/api/matches/${MATCH_ID}/balls`
        )

        if (!response.ok) {
          throw new Error('Unable to load ball history')
        }

        const data = await response.json()

        if (active && Array.isArray(data)) {
          addBalls(data)
        }
      } catch (err) {
        if (active) {
          setError(err.message)
        }
      }
    }

    async function syncMissedBalls() {
      try {
        const response = await fetch(
          `${API_URL}/api/matches/${MATCH_ID}/balls/sync?afterSequence=${lastSequence}`
        )

        if (!response.ok) {
          throw new Error('Unable to recover missed deliveries')
        }

        const missedBalls = await response.json()

        if (active && Array.isArray(missedBalls)) {
          addBalls(missedBalls)

          console.log(
            `Recovery complete. Latest sequence: ${lastSequence}`
          )
        }
      } catch (err) {
        if (active) {
          console.error('Ball recovery failed:', err)
          setError(err.message)
        }
      }
    }

    const client = new Client({
      webSocketFactory: () => new SockJS(`${API_URL}/ws`),

      reconnectDelay: 5000,

      onConnect: () => {
        if (!active) return

        setConnection('CONNECTED')
        setError('')

        client.subscribe(BALLS_TOPIC, (message) => {
          try {
            const newBall = JSON.parse(message.body)

            if (!active) return

            addBalls([newBall])
            loadMatch()
          } catch (err) {
            console.error('Unable to process live delivery:', err)
          }
        })

        // Subscribe to live fan chat messages
        client.subscribe(
          `/topic/matches/${MATCH_ID}/chat`,
          (message) => {
            try {
              const newMessage = JSON.parse(message.body)

              if (!active) return

              setChatMessages((previous) => {
                const exists = previous.some(
                  (item) => item.id === newMessage.id
                )

                if (exists) return previous

                return [...previous, newMessage].sort(
                  (a, b) =>
                    new Date(a.createdAt) - new Date(b.createdAt)
                )
              })
            } catch (err) {
              console.error('Unable to process chat message:', err)
            }
          }
        )

        syncMissedBalls()
      },

      onDisconnect: () => {
        if (active) {
          setConnection('DISCONNECTED')
        }
      },

      onWebSocketClose: () => {
        if (active) {
          setConnection('RECONNECTING')
        }
      },

      onStompError: (frame) => {
        console.error('STOMP error:', frame.headers.message)

        if (active) {
          setConnection('ERROR')
        }
      }
    })

    async function initialize() {
      await Promise.all([
        loadMatch(),
        loadBalls()
      ])

      if (active) {
        client.activate()
      }
    }

    initialize()

    return () => {
      active = false
      client.deactivate()
    }
  }, [])

  // Prediction and leaderboard loading
  useEffect(() => {
    let active = true

    async function loadPredictionData() {
      try {
        const [predictionsResponse, leaderboardResponse] =
          await Promise.all([
            fetch(`${API_URL}/api/matches/${MATCH_ID}/predictions`),
            fetch(`${API_URL}/api/matches/${MATCH_ID}/predictions/leaderboard`)
          ])

        if (!predictionsResponse.ok || !leaderboardResponse.ok) {
          throw new Error('Unable to load prediction data')
        }

        const predictions = await predictionsResponse.json()
        const leaderboardData = await leaderboardResponse.json()

        if (!active) return

        setLeaderboard(leaderboardData)

        const existingPrediction = predictions.find(
          (prediction) => prediction.userId === userId
        )

        if (existingPrediction) {
          setHasPredicted(true)
          setPredictedWinner(existingPrediction.predictedWinner)
        }
      } catch (err) {
        if (active) {
          console.error('Prediction loading failed:', err)
        }
      }
    }

    loadPredictionData()

    // Refresh the leaderboard periodically
    const interval = setInterval(loadPredictionData, 10000)

    return () => {
      active = false
      clearInterval(interval)
    }
  }, [userId])

  // Load saved chat history from MongoDB
  useEffect(() => {
    let active = true

    async function loadChatMessages() {
      try {
        const response = await fetch(
          `${API_URL}/api/matches/${MATCH_ID}/chat`
        )

        if (!response.ok) {
          throw new Error('Unable to load chat messages')
        }

        const data = await response.json()

        if (active && Array.isArray(data)) {
          setChatMessages((previous) => {
  const combined = new Map()

  previous.forEach((message) => {
    combined.set(message.id, message)
  })

  data.forEach((message) => {
    combined.set(message.id, message)
  })

  return Array.from(combined.values()).sort(
    (a, b) =>
      new Date(a.createdAt) - new Date(b.createdAt)
  )
})
        }
      } catch (err) {
        if (active) {
          setChatError(err.message)
        }
      }
    }

    loadChatMessages()

    return () => {
      active = false
    }
  }, [])

  // Send a fan chat message
  async function sendChatMessage(event) {
    event.preventDefault()

    const message = chatInput.trim()

    if (!message || chatSending) return

    if (!username.trim()) {
      setChatError('Please enter your username in the prediction section.')
      return
    }

    setChatSending(true)
    setChatError('')

    try {
      const response = await fetch(
        `${API_URL}/api/matches/${MATCH_ID}/chat`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            userId,
            username: username.trim(),
            message
          })
        }
      )

      const data = await response.json().catch(() => ({}))

      if (!response.ok) {
        throw new Error(data.message || 'Unable to send message.')
      }

      // The API response adds the message immediately.
      // The ID check prevents a duplicate when WebSocket broadcasts it.
      setChatMessages((previous) => {
        const exists = previous.some(
          (item) => item.id === data.id
        )

        if (exists) return previous

        return [...previous, data].sort(
          (a, b) =>
            new Date(a.createdAt) - new Date(b.createdAt)
        )
      })

      setChatInput('')
    } catch (err) {
      setChatError(err.message)
    } finally {
      setChatSending(false)
    }
  }

  // Submit a prediction
  async function submitPrediction(event) {
    event.preventDefault()

    if (hasPredicted || predictionLoading) return

    if (!username.trim()) {
      setPredictionMessage('Please enter your username.')
      return
    }

    setPredictionLoading(true)
    setPredictionMessage('')

    try {
      const response = await fetch(
        `${API_URL}/api/matches/${MATCH_ID}/predictions`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            userId,
            username: username.trim(),
            predictedWinner
          })
        }
      )

      const data = await response.json().catch(() => ({}))

      if (!response.ok) {
        throw new Error(
          data.message || 'Unable to submit prediction.'
        )
      }

      setHasPredicted(true)
      setPredictionMessage(
        `Prediction submitted successfully! You selected ${predictedWinner}.`
      )

      // Refresh leaderboard after successful submission
      const leaderboardResponse = await fetch(
        `${API_URL}/api/matches/${MATCH_ID}/predictions/leaderboard`
      )

      if (leaderboardResponse.ok) {
        const leaderboardData = await leaderboardResponse.json()
        setLeaderboard(leaderboardData)
      }
    } catch (err) {
      setPredictionMessage(err.message)
    } finally {
      setPredictionLoading(false)
    }
  }
    // Ask Krikbuzz AI about the live match
  async function askKrikbuzzAI(event) {
    event.preventDefault()

    const question = aiQuestion.trim()

    if (!question || aiLoading) return

    setAiLoading(true)
    setAiError('')
    setAiAnswer('')

    try {
      const response = await fetch(
        `${API_URL}/api/matches/${MATCH_ID}/ask`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({ question })
        }
      )

      const data = await response.json().catch(() => ({}))

      if (!response.ok) {
        throw new Error(
          data.error || data.message || 'Krikbuzz AI is unavailable.'
        )
      }

      setAiAnswer(data.answer || 'No answer received from Krikbuzz AI.')
    } catch (err) {
      setAiError(err.message)
    } finally {
      setAiLoading(false)
    }
  }

  // Match information
  const latestBall = balls[0]

  const teamA = match?.teamA || 'India'
  const teamB = match?.teamB || 'Australia'

  const currentInnings = match?.currentInnings || 1

  const currentBattingTeam =
    match?.currentBattingTeam || teamA

  const isTeamABatting = currentInnings === 1

  const status = match?.status || 'LOADING'

  return (
    <main className="app">

      {/* Header */}
      <header className="topbar">
        <a className="brand" href="/">
          <span className="brand-icon">K</span>

          <span>
            KRiK<span className="brand-green">BUZZ</span>
          </span>

          <span className="brand-live">LIVE</span>
        </a>

        <div className="connection">
          <span
            className={`connection-dot ${connection.toLowerCase()}`}
          />
          {connection}
        </div>
      </header>

      {/* Page heading */}
      <section className="page-heading">
        <div>
          <p className="eyebrow">CRICKET. CONNECTED.</p>

          <h1>
            Match <span>Centre</span>
          </h1>

          <p className="subheading">
            Every ball. Every moment. Live.
          </p>
        </div>

        <div className="live-label">
          <span className="pulse" />
          {status === 'LIVE' ? 'LIVE MATCH' : status}
        </div>
      </section>

      {error && (
        <div className="error-message">
          {error}. Check that your Spring Boot backend is running.
        </div>
      )}

      {/* Scoreboard */}
      <section className="score-card">

        <div className="match-meta">
          <span>INTERNATIONAL MATCH</span>

          <span className="live-tag">
            <span className="pulse" /> LIVE
          </span>
        </div>

        <div className="innings-info">
          <span>INNINGS {currentInnings}</span>
          <span>CYCLE {match?.cycleNumber || 1}</span>
          <span>BATTING: {currentBattingTeam}</span>
        </div>

        <div className="teams">

          <div className={`team ${isTeamABatting ? 'batting' : ''}`}>
            <div className="team-flag">🇮🇳</div>

            <h2>{teamA}</h2>

            <p className="team-label">
              {isTeamABatting ? 'BATTING' : 'FIRST INNINGS'}
            </p>

            <div className="team-score">
              {match
                ? `${match.scoreA ?? 0}/${match.wicketsA ?? 0}`
                : '--/--'}
            </div>

            <p className="overs">
              OVERS {formatOvers(match?.oversA)}
            </p>
          </div>

          <div className="versus">VS</div>

          <div className={`team ${!isTeamABatting ? 'batting' : ''}`}>
            <div className="team-flag">🇦🇺</div>

            <h2>{teamB}</h2>

            <p className="team-label">
              {!isTeamABatting ? 'BATTING' : 'SECOND INNINGS'}
            </p>

            <div className="team-score">
              {match
                ? `${match.scoreB ?? 0}/${match.wicketsB ?? 0}`
                : '--/--'}
            </div>

            <p className="overs">
              OVERS {formatOvers(match?.oversB)}
            </p>
          </div>

        </div>

        <div className="score-footer">
          <span>Match ID: {MATCH_ID}</span>
          <span>Live ball updates enabled</span>
        </div>

      </section>

      {/* Prediction section */}
      <section className="prediction-section">
        <div className="panel-heading">
          <div>
            <p className="eyebrow">MAKE YOUR CALL</p>
            <h2>Predict the Winner</h2>
          </div>

          <span className="prediction-icon">🏆</span>
        </div>

        <p className="prediction-description">
          Who do you think will win this match?
          Make your prediction and see what other fans think.
        </p>

        <form onSubmit={submitPrediction} className="prediction-form">

          <label htmlFor="prediction-username">
            Your username
          </label>

          <input
            id="prediction-username"
            type="text"
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            placeholder="Enter your username"
            maxLength={30}
            disabled={hasPredicted || predictionLoading}
          />

          <label>Choose your winner</label>

          <div className="prediction-options">

            <button
              type="button"
              className={`prediction-option ${
                predictedWinner === teamA ? 'selected' : ''
              }`}
              onClick={() => setPredictedWinner(teamA)}
              disabled={hasPredicted || predictionLoading}
            >
              🇮🇳 {teamA}
            </button>

            <button
              type="button"
              className={`prediction-option ${
                predictedWinner === teamB ? 'selected' : ''
              }`}
              onClick={() => setPredictedWinner(teamB)}
              disabled={hasPredicted || predictionLoading}
            >
              🇦🇺 {teamB}
            </button>

          </div>

          <button
            type="submit"
            className="prediction-submit"
            disabled={hasPredicted || predictionLoading}
          >
            {predictionLoading
              ? 'Submitting...'
              : hasPredicted
                ? 'Prediction Submitted'
                : 'Submit Prediction'}
          </button>

          {predictionMessage && (
            <p
              className={`prediction-message ${
                predictionMessage.toLowerCase().includes('success')
                  ? 'success'
                  : 'failure'
              }`}
            >
              {predictionMessage}
            </p>
          )}

          {hasPredicted && (
            <p className="prediction-locked">
              Your prediction is locked for this match.
            </p>
          )}

        </form>

        {/* Team-wise leaderboard */}
        <div className="prediction-leaderboard">

          <div className="panel-heading">
            <div>
              <p className="eyebrow">FAN VOTES</p>
              <h2>Prediction Leaderboard</h2>
            </div>
          </div>

          {leaderboard.length === 0 ? (
            <p className="empty-state">
              No predictions yet. Be the first fan to vote!
            </p>
          ) : (
            leaderboard.map((entry, index) => {
              const totalVotes = leaderboard.reduce(
                (total, item) => total + item.predictionCount,
                0
              )

              const percentage = totalVotes > 0
                ? Math.round(
                    (entry.predictionCount / totalVotes) * 100
                  )
                : 0

              return (
                <div className="leaderboard-item" key={entry.team}>

                  <div className="leaderboard-details">
                    <strong>
                      {index === 0 ? '🥇 ' : ''}
                      {entry.team}
                    </strong>

                    <span>
                      {entry.predictionCount} votes · {percentage}%
                    </span>
                  </div>

                  <div className="leaderboard-track">
                    <div
                      className="leaderboard-fill"
                      style={{ width: `${percentage}%` }}
                    />
                  </div>

                </div>
              )
            })
          )}

        </div>
      </section>
            {/* Krikbuzz AI */}
      <section className="ai-section">
        <div className="panel-heading">
          <div>
            <p className="eyebrow">POWERED BY GEMINI AI</p>
            <h2>Ask Krikbuzz AI</h2>
          </div>

          <span className="ai-icon">✦</span>
        </div>

        <p className="prediction-description">
          Your personal cricket assistant. Ask about the live score,
          wickets, overs, recent deliveries or cricket rules.
        </p>

        <form className="ai-form" onSubmit={askKrikbuzzAI}>
          <textarea
            value={aiQuestion}
            onChange={(event) => setAiQuestion(event.target.value)}
            placeholder="Ask anything about this match..."
            maxLength={500}
            rows={3}
            disabled={aiLoading}
          />

          <div className="ai-form-footer">
            <span>{aiQuestion.length}/500 characters</span>

            <button
              type="submit"
              disabled={aiLoading || !aiQuestion.trim()}
            >
              {aiLoading ? 'Thinking...' : 'Ask Krikbuzz AI ✦'}
            </button>
          </div>
        </form>

        {aiError && (
          <div className="ai-error">
            {aiError}
          </div>
        )}

        {aiLoading && (
          <div className="ai-loading">
            Krikbuzz AI is analysing the live match...
          </div>
        )}

        {aiAnswer && (
          <div className="ai-answer">
            <div className="ai-answer-heading">
              <span className="ai-avatar">✦</span>
              <strong>Krikbuzz AI</strong>
              <span className="ai-badge">AI RESPONSE</span>
            </div>

            <div className="ai-answer-content">
              {aiAnswer}
            </div>
          </div>
        )}
      </section>
      {/* Fan Chat */}
      <section className="fan-chat-section">
        <div className="panel-heading">
          <div>
            <p className="eyebrow">LIVE FAN COMMUNITY</p>
            <h2>Fan Chat</h2>
          </div>

          <span className="live-tag">
            <span className="pulse" />
            LIVE CHAT
          </span>
        </div>

        <p className="prediction-description">
          Share your match reactions with fans watching live.
        </p>

        <div className="chat-messages" aria-live="polite">
  {chatMessages.length === 0 ? (
    <div className="empty-state">
      No messages yet. Start the conversation!
    </div>
  ) : (
    chatMessages.map((message) => {
      const isOwnMessage = message.userId === userId

      return (
        <div
          key={message.id}
          className={`chat-message ${
            isOwnMessage ? 'own-message' : 'other-message'
          }`}
        >
          <div className="chat-avatar">
            {(message.username || 'F').charAt(0).toUpperCase()}
          </div>

          <div className="chat-message-content">
            <div className="chat-message-header">
              <strong>
                {isOwnMessage ? 'You' : message.username}
              </strong>

              <small>
                {message.createdAt
                  ? new Date(message.createdAt).toLocaleTimeString([], {
                      hour: '2-digit',
                      minute: '2-digit',
                    })
                  : ''}
              </small>
            </div>

            <p>{message.message}</p>
          </div>
        </div>
      )
    })
  )}
</div>

        {chatError && (
          <p className="prediction-message failure">
            {chatError}
          </p>
        )}

        <form className="chat-form" onSubmit={sendChatMessage}>
          <input
            type="text"
            value={chatInput}
            onChange={(event) => setChatInput(event.target.value)}
            placeholder="Type your match reaction..."
            maxLength={300}
            disabled={chatSending}
            aria-label="Chat message"
          />

          <button
            type="submit"
            disabled={chatSending || !chatInput.trim()}
          >
            {chatSending ? 'Sending...' : 'Send'}
          </button>
        </form>

        <p className="chat-character-count">
          {chatInput.length}/300 characters
        </p>
      </section>

      {/* Main content */}
      <section className="content-grid">

        {/* Ball-by-ball commentary */}
        <div className="commentary-panel">

          <div className="panel-heading">
            <div>
              <p className="eyebrow">REAL-TIME UPDATES</p>
              <h2>Ball-by-ball</h2>
            </div>

            <span className="ball-count">
              {balls.length} BALLS
            </span>
          </div>

          {latestBall && (
            <div className="latest-ball">

              <div className="latest-label">
                LATEST DELIVERY
              </div>

              <div className="latest-content">

                <span className="latest-number">
                  {latestBall.over}.{latestBall.ball}
                </span>

                <div>
                  <strong>{latestBall.commentary}</strong>

                  <p>
                    {latestBall.battingTeam || 'Historical delivery'}
                    {' · '}
                    {latestBall.innings
                      ? `Innings ${latestBall.innings}`
                      : 'Previous record'}
                  </p>
                </div>

                <span className={`run-badge ${
                  latestBall.wicket
                    ? 'wicket'
                    : latestBall.runs === 4 || latestBall.runs === 6
                      ? 'boundary'
                      : ''
                }`}>
                  {latestBall.wicket ? 'W' : latestBall.runs}
                </span>

              </div>
            </div>
          )}

          <div className="ball-list">

            {balls.length === 0 ? (
              <div className="empty-state">
                Waiting for the first delivery...
              </div>
            ) : (
              balls.map((ball) => (
                <div className="ball-item" key={ball.sequence}>

                  <span className="ball-over">
                    {ball.over}.{ball.ball}
                  </span>

                  <div className="ball-details">
                    <strong>{ball.commentary}</strong>

                    <small>
                      Ball #{ball.sequence}
                      {' · '}
                      {ball.battingTeam || 'Historical'}
                      {ball.innings ? ` · Innings ${ball.innings}` : ''}
                    </small>
                  </div>

                  <span className={`run-badge ${
                    ball.wicket
                      ? 'wicket'
                      : ball.runs === 4 || ball.runs === 6
                        ? 'boundary'
                        : ''
                  }`}>
                    {ball.wicket ? 'W' : ball.runs}
                  </span>

                </div>
              ))
            )}

          </div>
        </div>

        {/* Match status */}
        <aside className="side-panel">

          <div className="panel-heading">
            <div>
              <p className="eyebrow">MATCH STATUS</p>
              <h2>Live Centre</h2>
            </div>

            <span className="status-icon">●</span>
          </div>

          <div className="status-box">
            <span>WEBSOCKET</span>
            <strong>{connection}</strong>
          </div>

          <div className="status-box">
            <span>CURRENT INNINGS</span>
            <strong>{currentInnings} / 2</strong>
          </div>

          <div className="status-box">
            <span>CURRENT BATTER TEAM</span>
            <strong>{currentBattingTeam}</strong>
          </div>

          <div className="status-box">
            <span>LAST DELIVERY</span>
            <strong>
              {latestBall
                ? `${latestBall.over}.${latestBall.ball}`
                : 'Waiting...'}
            </strong>
          </div>

          <div className="status-box">
            <span>TOTAL BALLS LOADED</span>
            <strong>{balls.length}</strong>
          </div>

          <div className="status-box">
            <span>MATCH STATUS</span>
            <strong>{status}</strong>
          </div>

          <div className="side-note">
            <span className="note-icon">✦</span>

            <p>
              Stay connected. Every delivery is broadcast
              live to all fans watching this match.
            </p>
          </div>

        </aside>
      </section>

      {/* Footer */}
      <footer className="footer">
        <span>© 2026 KRIKBUZZ LIVE</span>
        <span>BUILT FOR THE LOVE OF CRICKET</span>
      </footer>

    </main>
  )
}

export default App
