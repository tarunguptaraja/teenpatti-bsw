# WebSocket Protocol — Apna Teen Patti

Protocol version: **1**
Endpoint: `ws://{host}/v1/ws?user_id={user_id}&session_id={session_id}`

---

## Client → Server Messages (`ClientMessage`)

| Field | Type | Description |
|---|---|---|
| `type` | string | Message type (see below) |
| `session_id` | string | Resume: existing session ID |
| `table_id` | string | Target table ID |
| `hand_id` | string | Current hand ID (deduplication) |
| `action` | string | Game action: BLIND, CHAAL, PACK, SEE, SHOW, SIDESHOW |
| `amount` | int64 | Raise amount (optional) |
| `client_seq` | int64 | Monotonic sequence number (deduplication) |
| `last_versions` | map[string]int64 | Table version map for delta sync |

### Client Message Types

| Type | Description |
|---|---|
| `HELLO` | Initial handshake |
| `PING` | Keep-alive ping |
| `RESUME` | Resume existing session by session_id |
| `SUBSCRIBE_TABLE` | Subscribe to table snapshot updates |
| `UNSUBSCRIBE_TABLE` | Unsubscribe from table updates |
| `WATCH_TABLE` | Spectate a table |
| `UNWATCH_TABLE` | Stop spectating |
| `PLAYER_ACTION` | Submit game action (BLIND/CHAAL/PACK/SEE/SHOW/SIDESHOW) |

---

## Server → Client Messages (`ServerMessage`)

| Field | Type | Description |
|---|---|---|
| `type` | string | Message type (see below) |
| `session_id` | string | Assigned session ID |
| `node_id` | string | Server node ID |
| `table_id` | string | Associated table |
| `error` | string | Error description (if any) |
| `protocol_version` | int | Server protocol version |
| `payload` | any | Message-specific payload |

### Server Message Types

| Type | Description |
|---|---|
| `WELCOME` | Handshake response with session_id + protocol_version |
| `PONG` | Keep-alive pong |
| `RESUME_OK` | Session resumed successfully |
| `TABLE_SNAPSHOT` | Full table state snapshot |
| `PRIVATE_CARDS` | Player's hole cards (after SEE action) |
| `SESSION_TAKEN_OVER` | Another device became active for this account |
| `ERROR` | Error response |
| `ROUTE_HINT` | Redirect to correct node for table |

---

## Game Actions

| Action | When Allowed | Description |
|---|---|---|
| `BLIND` | Player is blind (unseen) | Call at blind rate (half of seen rate) |
| `CHAAL` | Player has seen cards | Call at full rate |
| `PACK` | Always | Fold hand |
| `SEE` | Player is blind | Look at own cards |
| `SHOW` | Both players seen, heads-up | Force showdown |
| `SIDESHOW` | Both players seen | Request comparison with prev player |

---

## Session Flow

```
Client                          Server
  │──── HELLO ──────────────────→│
  │←─── WELCOME (session_id) ────│
  │
  │──── SUBSCRIBE_TABLE ─────────→│
  │←─── TABLE_SNAPSHOT ───────────│  (and on every state change)
  │
  │──── PLAYER_ACTION ───────────→│
  │←─── TABLE_SNAPSHOT ───────────│  (updated state)
  │
  │  [disconnect / reconnect]
  │
  │──── HELLO (session_id) ──────→│
  │←─── RESUME_OK ────────────────│
  │←─── TABLE_SNAPSHOT ───────────│  (fresh state for each subscribed table)
```
