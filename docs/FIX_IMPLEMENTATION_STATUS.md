# FIX Gateway / FIX Engine – Implementation Status

This document maps the requested FIX Gateway/FIX Engine functionality to the current codebase: what is implemented, how it flows through classes and methods, and what is missing for further implementation planning.

---

## 1. Network Layer

### 1.1 TCP Connection Management

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **TCP connection management** | **Implemented** | Acceptor and initiator create TCP connections; connection object wraps socket I/O. |

**Class and method flow:**

- **Server (accept incoming):**
  - `FIXAcceptor(int port)` – creates `ServerSocket`, binds to port.
  - `FIXAcceptor.accept()` – blocks on `ServerSocket.accept()`, wraps `Socket` in `FIXConnection`, returns `FIXConnection`.
- **Client (connect outbound):**
  - `FIXInitiator.connect(String host, int port)` or `connect(host, port, timeoutMs)` – creates `Socket`, connects to host:port, wraps in `FIXConnection`.
- **Connection usage:**
  - `FIXConnection.getInputStream()` / `getOutputStream()` – delegate to underlying `Socket`; `ensureOpen()` throws if connection is closed.
  - `FIXConnection.close()` – closes socket; `isClosed()` reflects closed state.

**Relevant classes:** `com.fixprotocol.transport.FIXAcceptor`, `FIXInitiator`, `FIXConnection`.

---

### 1.2 SSL/TLS (Encrypted FIX)

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **SSL/TLS** | **Not implemented** | Only plain TCP sockets are used. No `SSLSocket`, `SSLServerSocket`, or TLS configuration. |

**Current state:** `FIXAcceptor` uses `ServerSocket`, `FIXInitiator` uses `Socket`. No encryption layer.

**Suggested direction:** Introduce `SSLSocket`/`SSLServerSocket` (or a `SocketFactory` abstraction) and optional TLS configuration (e.g. keystore/truststore) so connections can be created over TLS when required.

---

### 1.3 Socket Management

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Socket management** | **Implemented** | Single connection per socket; open/close and stream access are centralized. |

**Flow:**

- One `Socket` per `FIXConnection`. Creation is in `FIXAcceptor.accept()` and `FIXInitiator.connect(...)`.
- Lifecycle: create → use streams → `FIXConnection.close()` → `Socket.close()`. No pool or reconnect logic in the connection class.

**Relevant classes:** `FIXConnection`, `FIXAcceptor`, `FIXInitiator`.

---

### 1.4 Heartbeat Monitoring

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Heartbeat monitoring** | **Implemented** | Timer/scheduler in `FIXSessionHandler` sends heartbeats and detects missing peer traffic via Test Request and timeout. |

**Current state:**

- **Send side:** A scheduled task runs at the interval derived from `HeartBtInt` (tag 108). If no message has been sent for that interval, the handler sends Heartbeat (35=0) via `sendSessionMessage(MsgType.HEARTBEAT, null)`.
- **Receive side:** Every inbound message (including Heartbeat) updates `lastReceivedTimeMillis`. If no message is received within `RECEIVE_TIMEOUT_MULTIPLIER * HeartBtInt`, the handler sends a Test Request (35=1) with a unique TestReqID. If no response (e.g. Heartbeat with same TestReqID) is received within the heartbeat interval, it calls `sendLogoutAndClose("Heartbeat timeout")`.
- **Lifecycle:** `startHeartbeatTasks()` is called when the session is established (first message or `createSessionAsInitiator`); `stopHeartbeatTasks()` runs on close or Logout.

**Relevant classes:** `FIXSessionHandler` (`startHeartbeatTasks`, `heartbeatTick`, `stopHeartbeatTasks`, `lastSentTimeMillis`, `lastReceivedTimeMillis`, `pendingTestReqId`).

---

### 1.5 Connection Recovery

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Connection recovery** | **Not implemented** | No automatic reconnect, backoff, or recovery after disconnect. |

**Current state:** If the socket breaks or is closed, the application must create a new connection (e.g. new `FIXInitiator().connect(...)`). No retry, exponential backoff, or “reconnect and logon again” logic.

**Suggested direction:** Add an initiator/connector component that, on disconnect or failure, retries connect and (optionally) sends Logon again, with configurable backoff and max retries.

---

## 2. FIX Session Layer

### 2.1 Logon (35=A)

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Logon (35=A)** | **Implemented** | Server and client use `FIXSessionHandler`; session state (including sequence numbers and HeartBtInt) is persisted via `SessionStore`; Logon ack is sent via session layer with correct seq. |

**Class and method flow:**

- **Session establishment:** When the first message is received and `sessionId == null`, `FIXSessionHandler.processOneMessage()` derives `SessionID` and `HeartBtInt` (108) from the message, then `store.getOrCreate(sessionId, firstSeq+1, firstSeq, heartBtInt)` creates or loads persisted state. Heartbeat tasks are started via `startHeartbeatTasks()`.
- **Client (initiator):** Before sending the first message (e.g. Logon), call `createSessionAsInitiator(sessionId, heartBeatIntSec)` so state is created with nextOutgoing=1, nextExpectedIncoming=2; then send Logon via `sendFromSession(logon)`.
- **Server (acceptor) response:** Application (e.g. `LogonAckApplication.fromAdmin(message, sessionId)`) returns the Logon ack; handler sends it via `sendFromSession(response)`, which assigns the next outgoing sequence and persists to `SessionStore` and outbound store.

**Relevant classes:** `FIXSessionHandler`, `SessionStore`, `SessionState`, `FIXConnectionHandler`, `FIXBuilder`, `FIXParser`, `LogonAckApplication`, `SessionID.fromMessage(message)`.


---

### 2.2 Logout (35=5)

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Logout (35=5)** | **Implemented** | Incoming Logout is handled; Logout response is sent and connection closed; Logout is sent on internal errors and heartbeat timeout. |

**Current state:**

- **Incoming Logout:** In `FIXSessionHandler.processOneMessage()`, when `MsgType.LOGOUT` is detected, `handleLogoutReceived(msg)` is called: it sends a Logout response (if not already sent), flushes, then closes the connection and stops heartbeat tasks.
- **Outgoing Logout:** `sendLogoutAndClose(reason)` sends Logout (with optional Text reason), flushes, then closes the connection. It is used on sequence errors, heartbeat timeout, and other internal error paths.

**Relevant classes:** `FIXSessionHandler` (`handleLogoutReceived`, `sendLogoutAndClose`, `closeConnection`, `stopHeartbeatTasks`).

---

### 2.3 Heartbeats (35=0)

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Heartbeats (35=0)** | **Implemented** | Automatic send on idle timer; incoming Heartbeats are treated as activity and consume sequence; Test Request response is Heartbeat with TestReqID. |

**Current state:** In `FIXSessionHandler`, Heartbeats are sent by the heartbeat scheduler when no other message has been sent within the HeartBtInt interval. Incoming Heartbeat (35=0) is recognized in `processOneMessage()`, updates `lastReceivedTimeMillis` (and clears `pendingTestReqId`), and is not delegated to the application. Response to Test Request (35=1) is a Heartbeat (35=0) carrying the same TestReqID (112).

**Relevant classes:** `FIXSessionHandler` (`heartbeatTick`, `sendSessionMessage`, `processOneMessage` for 35=0 and 35=1).

---

### 2.4 Test Requests (35=1)

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Test Request (35=1)** | **Implemented** | Incoming Test Request is answered with Heartbeat (35=0) carrying the same TestReqID (112). Outgoing Test Request is sent when no message received within receive timeout. |

**Current state:** In `FIXSessionHandler.processOneMessage()`, when `MsgType.TEST_REQUEST` is detected, `handleTestRequest(msg)` is called: it sends a Heartbeat via `sendSessionMessage(MsgType.HEARTBEAT, testReqId)` so the response includes tag 112 with the same value. The heartbeat monitor also sends Test Request when `recvIdleMs >= recvTimeoutMs` and expects a Heartbeat with that TestReqID; if none arrives within the interval, it calls `sendLogoutAndClose("Heartbeat timeout")`.

**Relevant classes:** `FIXSessionHandler` (`handleTestRequest`, `heartbeatTick`, `pendingTestReqId`).

---

### 2.5 Resend Requests (35=2)

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Resend Request (35=2)** | **Implemented** | Outbound message store; resend with PossDupFlag/OrigSendingTime; gap fill via Sequence Reset. |

**Class and method flow:**

- **Outbound store:** `OutboundMessageStore` (interface), `H2OutboundMessageStore`, `OutboundMessageEntity`/`OutboundMessageRepository`. Each outbound message that consumes a sequence number is persisted (session id, MsgSeqNum, raw message, SendingTime, MsgType) before writing to the socket.
- **Resend handling:** In `FIXSessionHandler.processOneMessage()`, when MsgType is Resend Request (35=2), `handleResendRequest(msg)` is invoked. It reads BeginSeqNo (7) and EndSeqNo (16); if EndSeqNo=0, it is set to the last sent sequence from the store. For each sequence in range: if the message exists in the store, it is replayed with PossDupFlag=Y, OrigSendingTime (original 52), and SendingTime (current time), and written via `writeRaw` without incrementing nextOutgoingSeqNum. If the message does not exist, the sequence is added to a missing list. Contiguous missing ranges are coalesced and a Gap Fill (Sequence Reset 35=4, GapFillFlag=Y, NewSeqNo) is sent for each range; each Gap Fill consumes a new outgoing sequence number.
- **Replay semantics:** Replay is session repair only; replayed messages are not passed to the application layer and do not re-trigger business handlers. Original content is preserved; only header fields 43, 122, 52 are updated for the resend.

**Relevant classes:** `FIXSessionHandler` (handleResendRequest, sendReplay, sendGapFill, coalesceGaps), `OutboundMessageStore`, `H2OutboundMessageStore`, `FIXConnectionHandler` (buildRaw, writeRaw).

---

### 2.6 Sequence Number Tracking

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Sequence number tracking** | **Implemented** | Next-outgoing and next-expected-incoming are held in `SessionState`, persisted via `SessionStore`; assigned and validated in `FIXSessionHandler`. |

**Current state:**

- **Outgoing:** Each message sent through `sendFromSession()` gets the next sequence via `state.getAndIncrementOutgoing()`; the updated state is persisted with `store.save(sessionId, state)`. Initiator can call `createSessionAsInitiator(sessionId, heartBeatIntSec)` to initialize state (e.g. nextOutgoing=1, nextExpected=2).
- **Incoming:** For each received message, `processOneMessage()` compares `msg.getMsgSeqNum()` to `state.getNextExpectedIncomingSeqNum()`. If seq < expected, duplicate handling (PossDupFlag/OrigSendingTime) or Logout; if seq > expected, Resend Request / gap fill path; if seq == expected, expected is incremented and state is persisted.
- **Persistence:** `SessionStore` (e.g. backed by DB) stores and recovers state per `SessionID`; `SessionState` holds `nextOutgoingSeqNum` and `nextExpectedIncomingSeqNum` (and `heartBeatIntSec`).

**Relevant classes:** `FIXSessionHandler` (`processOneMessage`, `sendFromSession`, `createSessionAsInitiator`), `SessionState`, `SessionStore`.

---

### 2.7 Gap Fill Handling

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Gap fill handling** | **Implemented** | Sequence Reset (35=4) with GapFillFlag=Y and NewSeqNo when resend not possible. |

**Current state:** When handling a Resend Request, any sequence number in the requested range that is not found in the outbound message store is treated as a gap. Contiguous gaps are coalesced into ranges; for each range, a single Sequence Reset (35=4) is sent with GapFillFlag=Y and NewSeqNo set to the first sequence after the skipped range. The Gap Fill message consumes a new outgoing sequence number. See 2.5 for the full flow.

---

## 3. FIX Parsing

### 3.1 Parse tag=value format

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Parse tag=value format** | **Implemented** | Full parsing of tag=value with configurable delimiter. |

**Class and method flow:**

- Entry: `FIXParser.parse(String rawMessage)` or `parse(rawMessage, validate)`.
- `detectDelimiter(rawMessage)` – chooses SOH or PIPE.
- `splitIntoFields(rawMessage, delimiter)` – split by delimiter.
- For each field string: `parseField(fieldStr)` – find `=`, parse tag as integer, value as substring after `=`, return `Map.Entry<Integer, String>`; invalid tag format throws `FIXParseException`.
- All pairs are set on a new `FIXMessage` via `message.setField(tag, value)`.
- If `validate` is true, `validateMessage(...)` is called (see below).

**Relevant classes:** `com.fixprotocol.parser.FIXParser`, `com.fixprotocol.core.FIXMessage`.

---

### 3.2 Basic field validation

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Basic field validation** | **Implemented** | Tag must be positive integer; structure and required tags validated. |

**Flow:**

- In `parseField`: tag must be numeric and &gt; 0; otherwise `FIXParseException`.
- In `validateMessage`: required tags 8, 9, 35, 10 must be present; `validateFieldOrder` enforces 8 first, 9 second, 35 third, 10 last. Body length and checksum validated (see below).

**Relevant:** `FIXParser.validateMessage`, `validateFieldOrder`, `parseField`.

---

### 3.3 Validate checksum

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Validate checksum** | **Implemented** | Checksum (Tag 10) verified on parse when validation is on. |

**Class and method flow:**

- `FIXParser.validateMessage(...)` → `validateChecksum(rawMessage)`.
- `ChecksumCalculator.verify(rawMessage)` – finds “10=” in raw message, computes checksum on everything before it (sum of bytes mod 256, 3-digit format), compares to value in message; returns true/false; invalid format can throw `FIXParseException`.
- If verify fails, parser throws `FIXParseException` with expected vs actual.

**Relevant classes:** `FIXParser`, `com.fixprotocol.parser.ChecksumCalculator` (calculate, verify, extractChecksum).

---

### 3.4 Validate required tags

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Validate required tags** | **Implemented** | Header/trailer required tags enforced in parser and builder. |

**Flow:**

- **Parser:** `validateMessage` checks presence of BeginString (8), BodyLength (9), MsgType (35), CheckSum (10). Order enforced in `validateFieldOrder`.
- **Builder:** `FIXBuilder.build(message)` calls `validateRequiredFields(message)`: MsgType (35), SenderCompID (49), TargetCompID (56), MsgSeqNum (34), SendingTime (52) must be present; otherwise `IllegalArgumentException`.

**Relevant:** `FIXParser.validateMessage`, `validateFieldOrder`; `FIXBuilder.validateRequiredFields`.

---

### 3.5 Convert into internal structured object

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Convert into internal structured object** | **Implemented** | All tag=value pairs become a `FIXMessage` (map of tag → value). |

**Flow:**

- `FIXParser.parse(...)` creates one `FIXMessage`, fills it via `setField(tag, value)` for each parsed field.
- `FIXMessage` holds `LinkedHashMap<Integer, String>` and provides get/set by tag, typed getters (getFieldAsInt, getFieldAsDouble, getFieldAsDateTime, etc.), and helpers (getMsgType(), getSenderCompID(), getMsgSeqNum(), etc.).

**Relevant classes:** `com.fixprotocol.core.FIXMessage`, `FIXParser`.

---

## 4. Client Response (Execution Report flow)

### 4.1 Execution Report from exchange to gateway

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Execution Report from exchange → FIX Gateway** | **Not implemented** | No dedicated “exchange connection” or pipeline that receives 35=8 and forwards to client. |

**Current state:** The transport is generic (TCP + `FIXConnectionHandler`). An integration could read messages from a socket (e.g. representing the exchange) and parse them with `FIXConnectionHandler.readMessage()` → `FIXParser.parse(...)`. So “receive Execution Report from exchange” is possible only if the application explicitly uses the same connection for that role and dispatches on MsgType. There is no built-in “exchange side” vs “client side” or routing of 35=8 to the correct client session.

---

### 4.2 FIX Gateway parses inbound Execution Report

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Gateway parses inbound Execution Report** | **Supported by parser** | Parsing and building 35=8 is supported; no gateway-specific handling. |

**Flow:**

- Any FIX message, including 35=8, is parsed by `FIXConnectionHandler.readMessage()` → `MessageFramer.readMessage(in)` → `FIXParser.parse(raw)` → `FIXMessage`. Execution Report fields (e.g. OrdStatus, ExecType, OrderID, ClOrdID, LastPx, LastQty, CumQty, LeavesQty) are in `FixTags` and can be read via `message.getField(...)` or typed getters. No dedicated “ExecutionReport” DTO or validation beyond generic FIX validation.

**Relevant:** `FIXConnectionHandler`, `MessageFramer`, `FIXParser`, `FIXMessage`, `FixTags` (e.g. ORD_STATUS, EXEC_TYPE, ORDER_ID, CL_ORD_ID, LAST_PX, LAST_QTY, CUM_QTY, LEAVES_QTY).

---

### 4.3 Gateway sends Execution Report to client

| Aspect | Status | Implementation Details |
|--------|--------|------------------------|
| **Gateway sends Execution Report to client** | **Not implemented** | No application callback for app messages; no routing of 35=8 to client connection. |

**Current state:** `FIXApplication` only has `fromAdmin(...)`. There is no `fromApp(...)` (or similar) for application messages like Execution Report. So even if the gateway receives 35=8 on one connection, there is no standard callback to handle it and no built-in logic to forward it to the client connection (e.g. by SessionID or TargetCompID). Tests show that building and parsing Execution Report messages work (`FIXBuilderTest.shouldRoundTripExecutionReport`, `FIXParserTest.shouldParseExecutionReport`), but the gateway flow “exchange → parse → send to client” is not implemented.

**Suggested direction:** (1) Extend `FIXApplication` with `fromApp(FIXMessage message, SessionID sessionId)` (and optionally `toApp`). (2) In the main read loop, route application messages (e.g. by `message.isApplicationMessage()`) to `fromApp`. (3) Implement gateway logic: in `fromApp`, if MsgType is Execution Report (35=8), determine the client session (e.g. by TargetCompID/SenderCompID or session map) and send the same (or transformed) message on that client’s `FIXConnectionHandler.writeMessage(...)`.

---

## 5. Summary Tables

### 5.1 Implemented

| Area | Feature | Main classes / methods |
|------|----------|-------------------------|
| Network | TCP connection management | `FIXAcceptor`, `FIXInitiator`, `FIXConnection` |
| Network | Socket management | `FIXConnection` (wrap Socket, streams, close) |
| Network | Heartbeat monitoring | `FIXSessionHandler.startHeartbeatTasks`, `heartbeatTick`; send 35=0 when idle; Test Request on recv timeout; disconnect on heartbeat timeout |
| Session | Logon (35=A) | `FIXSessionHandler.processOneMessage`, `createSessionAsInitiator`; `SessionStore`, `SessionState`; `LogonAckApplication.fromAdmin`, `sendFromSession` |
| Session | Logout (35=5) | `FIXSessionHandler.handleLogoutReceived`, `sendLogoutAndClose` |
| Session | Heartbeats (35=0) | `FIXSessionHandler.heartbeatTick`, `sendSessionMessage`; incoming 35=0 as activity |
| Session | Test Request (35=1) | `FIXSessionHandler.handleTestRequest`; Heartbeat with TestReqID; monitor sends Test Request on recv timeout |
| Session | Sequence number tracking | `FIXSessionHandler.processOneMessage`, `sendFromSession`; `SessionState`, `SessionStore` (persist next out / expected in) |
| Session | Outbound message store | `OutboundMessageStore`, `H2OutboundMessageStore`; persist before send; resend/gap fill |
| Session | Resend Request (35=2) | `FIXSessionHandler.handleResendRequest`; replay with PossDupFlag/OrigSendingTime or Gap Fill |
| Session | Gap fill (35=4) | `sendGapFill`; Sequence Reset with GapFillFlag=Y, NewSeqNo; coalesced ranges |
| Parsing | Tag=value parse | `FIXParser.parse`, `parseField`, `splitIntoFields` |
| Parsing | Basic field validation | `FIXParser.validateMessage`, `parseField` (tag &gt; 0) |
| Parsing | Checksum validation | `ChecksumCalculator.verify`, `FIXParser.validateChecksum` |
| Parsing | Required tags | `FIXParser.validateMessage`, `FIXBuilder.validateRequiredFields` |
| Parsing | Internal object | `FIXMessage` (map + getters/setters) |
| Messaging | Framing | `MessageFramer.readMessage`, `FIXParser.computeMessageLength` |
| Messaging | Build raw FIX | `FIXBuilder.build`, `ChecksumCalculator.calculate` |
| Session ID | From message | `SessionID.fromMessage(FIXMessage)` |

### 5.2 Not implemented (for planning)

| Area | Feature | Notes |
|------|----------|--------|
| Network | SSL/TLS | Add SSLSocket/SSLServerSocket or SocketFactory with TLS config |
| Network | Connection recovery | Reconnect + optional Logon retry with backoff |
| Client response | Execution Report flow | fromApp; route 35=8 from exchange connection to client connection |

---

## 6. Suggested implementation order

**Already implemented:** Session layer (Logon, Logout, sequence tracking, heartbeat monitoring, Heartbeats, Test Request response), Resend Request and gap fill, outbound message store.

**Remaining (suggested order):**

1. **Client response (gateway)**  
   - `fromApp` (and optionally `toApp`) on `FIXApplication`.  
   - Routing of Execution Report (35=8) from exchange connection to client session.

2. **Network**  
   - Connection recovery (reconnect + Logon with backoff).  
   - Optional SSL/TLS layer.

This order keeps application routing next, then robustness and security.
