# Domino Online — Classic Russian "Kozel"

A multiplayer browser-based domino game implementing classic Russian **Kozel** for **2, 3, or 4 human players** using private room codes and real-time WebSockets.

## Features

- **Authoritative Java 21 / Spring Boot 3 Backend**: All tile shuffling, dealing, legal move checks, drawing, passing, blocking detection, scoring, and match tracking run on the server.
- **Classic Kozel Rules (Configurable)**:
  - Standard 28-tile double-six set (`0-0` to `6-6`).
  - Supports 2, 3, or 4 players (`7 / 7 / 5` tiles by default, configurable in `application.yml`).
  - Highest double opens (fallback to heaviest tile).
  - Draw from boneyard one tile at a time until playable or empty; pass only when boneyard is empty and no legal move exists.
  - Round ends on empty hand or blocked board (lowest remaining pip total wins).
  - Penalty scoring up to `101` points ("Kozel" / Goat threshold).
- **Private Online Rooms & Reconnection**:
  - Random 6-character room codes (`ABCDEFGHJKLMNPQRSTUVWXYZ23456789`) and shareable invite links (`/?room=CODE`).
  - Per-player secret `rejoinToken` stored in browser `sessionStorage` to recover hands and resume paused turns after disconnects or page refreshes without leaking private tiles to other players.
  - Per-connection rate limiting (`30` messages / `5000 ms`) and room/session cleanup.
- **Responsive Frontend**:
  - Vanilla HTML5 / CSS3 / ES Modules (`frontend/`), automatically packaged into Spring Boot static resources.
  - Desktop, tablet, and mobile-friendly touch controls with clear pip rendering, double orientation, and left/right end selection.

## Project Structure

```text
domino-online/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/domino/
│       │   ├── DominoApplication.java
│       │   ├── config/        # DominoProperties, DominoConfig
│       │   ├── controller/    # HealthController (/api/health)
│       │   ├── dto/           # ClientMessage, ServerEvent, GameView, TileView, etc.
│       │   ├── game/          # GameEngine, GameState, DominoTile, TileSet, GameRules, ScoringService
│       │   ├── player/        # Player session & seat state
│       │   ├── realtime/      # ClientConnection, RoomService, RoomJanitor
│       │   ├── room/          # GameRoom, RoomManager, RoomCodeGenerator
│       │   ├── security/      # Names, RateLimiter
│       │   └── websocket/     # WebSocketConfig, DominoWebSocketHandler (/ws)
│       └── test/java/com/domino/
│           ├── game/GameEngineTest.java
│           ├── realtime/RoomServiceTest.java
│           └── websocket/WebSocketIntegrationTest.java
├── frontend/
│   ├── index.html
│   ├── css/styles.css
│   └── js/
│       ├── app.js
│       ├── tiles.js
│       └── ws.js
├── Dockerfile
└── docker-compose.yml
```

## Local Development

### Prerequisites
- Java 21+
- Maven 3.9+ (or the bundled `.tools/apache-maven-3.9.11/bin/mvn` if present)

### Run Tests
```bash
mvn -f backend/pom.xml test
```

### Run the Application
```bash
mvn -f backend/pom.xml spring-boot:run
```
Then open `http://localhost:8080` in two or more browser tabs/devices.

### Build Executable JAR
```bash
mvn -f backend/pom.xml package
java -jar backend/target/domino-online.jar
```

## Configuration (`backend/src/main/resources/application.yml`)

Configurable properties under `domino`:
- `allowed-origins`: WebSocket allowed origin patterns (set to your domain in production, e.g. `https://domino.example.com`).
- `away-grace-seconds`: Grace window (default `300`s) for disconnected players to reconnect before abandoning their seat.
- `room-ttl-minutes`: Idle room expiration (default `180`m).
- `rules.hand-size-2`, `rules.hand-size-3`, `rules.hand-size-4`: Initial deal sizes.
- `rules.scoring-mode`: `LOSER_RECORDS_OWN_PIPS` (classic Kozel) or `WINNER_GAINS_OPPONENTS_PIPS`.
- `rules.tie-policy`: `NO_PENALTY` or `ALL_RECORD_OWN_PIPS`.
- `rules.opening`: `HIGHEST_DOUBLE` or `LOWEST_DOUBLE`.
- `rules.goat-threshold`: Match limit (default `101`).

## Docker & Public Deployment

Run with Docker Compose:
```bash
docker compose up --build -d
```

When deploying behind a reverse proxy (Nginx, Caddy, Cloudflare, Fly.io, Railway, Render):
1. Ensure HTTP/1.1 `Upgrade: websocket` and `Connection: upgrade` headers are forwarded for `/ws`.
2. `server.forward-headers-strategy: framework` is enabled for TLS termination proxies.
3. Set `DOMINO_ALLOWED_ORIGINS` (or `domino.allowed-origins`) to your public origin URL.
