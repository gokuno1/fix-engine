# Execution Flow Map – Implemented Features

This document describes how execution flows from class to class (method to method) for each feature listed in **FIX_IMPLEMENTATION_STATUS.md**, Section 5.1 (Implemented). Use it to trace code paths when debugging or extending the engine.

**Conventions:**  
- Flows are written as **`Class.method()` → `OtherClass.otherMethod()`**  
- Package `com.fixprotocol` is abbreviated where the class name is unambiguous.  
- Optional or conditional branches are noted in *italics*.

---

## 1. Network – TCP connection management

### 1.1 Server (accept incoming)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller (e.g. `SimpleServer`) | — | Creates acceptor and waits for connection |
| 2 | `transport.FIXAcceptor` | `FIXAcceptor(int port)` | `new ServerSocket(port)`; stores in `serverSocket` |
| 3 | `transport.FIXAcceptor` | `accept()` | Blocks on `serverSocket.accept()` |
| 4 | `java.net.ServerSocket` | `accept()` | Returns `Socket` when client connects |
| 5 | `transport.FIXAcceptor` | `accept()` | `new FIXConnection(socket)`; returns `FIXConnection` |
| 6 | Caller | — | Uses `FIXConnection` for I/O (via handler) |

**Flow summary:**  
`FIXAcceptor(port)` → `ServerSocket(port)` → `FIXAcceptor.accept()` → `ServerSocket.accept()` → `FIXConnection(Socket)` → caller holds `FIXConnection`.

### 1.2 Client (connect outbound)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller (e.g. `SimpleClient`) | — | Connects to host:port |
| 2 | `transport.FIXInitiator` | `connect(String host, int port)` or `connect(host, port, timeoutMs)` | `new Socket()` |
| 3 | `java.net.Socket` | `connect(InetSocketAddress)` | TCP connect to host:port |
| 4 | `transport.FIXInitiator` | `connect(...)` | `new FIXConnection(socket)`; returns `FIXConnection` |
| 5 | Caller | — | Uses `FIXConnection` for I/O (via handler) |

**Flow summary:**  
`FIXInitiator.connect(host, port)` → `Socket.connect(InetSocketAddress)` → `FIXConnection(Socket)` → caller holds `FIXConnection`.

### 1.3 Connection usage (read/write)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| Read | Caller | — | Needs input stream |
| | `transport.FIXConnection` | `getInputStream()` | `ensureOpen()` → `socket.getInputStream()` |
| Write | Caller | — | Needs output stream |
| | `transport.FIXConnection` | `getOutputStream()` | `ensureOpen()` → `socket.getOutputStream()` |
| Close | `transport.FIXConnection` | `close()` | `socket.close()`; sets `closed = true` |

---

## 2. Network – Socket management

Socket lifecycle is tied to `FIXConnection`:

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| Create | `FIXAcceptor.accept()` or `FIXInitiator.connect()` | — | `Socket` created; passed to `FIXConnection(Socket)` |
| Use | `FIXConnection` | `getInputStream()` / `getOutputStream()` | Delegates to `socket.getInputStream()` / `socket.getOutputStream()`; `ensureOpen()` throws if closed |
| Close | `FIXConnection` | `close()` | `socket.close()`; no reconnect or pool in this class |

**Flow summary:**  
One `Socket` per `FIXConnection`. Creation in `FIXAcceptor.accept()` or `FIXInitiator.connect()`; use via `FIXConnection` streams; end via `FIXConnection.close()`.

---

## 3. Network – Heartbeat monitoring

### 3.1 Start heartbeat tasks (session established)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `processOneMessage()` *(first message)* or `createSessionAsInitiator()` | Sets `sessionId` / `state`; then calls |
| 2 | `transport.FIXSessionHandler` | `startHeartbeatTasks()` | If `scheduler == null`: creates `SingleThreadScheduledExecutor` |
| 3 | `transport.FIXSessionHandler` | `startHeartbeatTasks()` | `scheduler.scheduleAtFixedRate(this::heartbeatTick, intervalMs, intervalMs)` |
| 4 | `java.util.concurrent.ScheduledExecutorService` | `scheduleAtFixedRate(...)` | Runs `heartbeatTick()` every `heartBeatIntSec` seconds |

### 3.2 Send Heartbeat when idle (send side)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `heartbeatTick()` | `now - lastSentTimeMillis`; if `sendIdleMs >= heartBtMs`: |
| 2 | `transport.FIXSessionHandler` | `sendSessionMessage(MsgType.HEARTBEAT, null)` | Builds Heartbeat (35=0) message |
| 3 | `transport.FIXSessionHandler` | `sendFromSession(msg)` | Assigns seq, persists, writes (see **Section 8 – Sequence number tracking** and **Section 9 – Outbound message store**) |
| 4 | `transport.FIXConnectionHandler` | `writeRaw(raw)` | `connection.getOutputStream().write(bytes)`; `lastSentTimeMillis` updated |

### 3.3 Receive timeout → Test Request; no response → disconnect

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `heartbeatTick()` | `recvIdleMs = now - lastReceivedTimeMillis`; `recvTimeoutMs = RECEIVE_TIMEOUT_MULTIPLIER * heartBtMs` |
| 2 | `transport.FIXSessionHandler` | `heartbeatTick()` | If `pendingTestReqId != null` and timeout: `sendLogoutAndClose("Heartbeat timeout")` |
| 3 | *Else if* `recvIdleMs >= recvTimeoutMs` | `heartbeatTick()` | `pendingTestReqId = UUID`; build Test Request (35=1) with TestReqID; `sendFromSession(tr)` |
| 4 | Any inbound message | `processOneMessage()` | `lastReceivedTimeMillis = now`; `pendingTestReqId = null` (activity received) |

### 3.4 Stop heartbeat tasks (close / Logout)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `closeConnection()` | Called from `handleLogoutReceived` or `sendLogoutAndClose` |
| 2 | `transport.FIXSessionHandler` | `stopHeartbeatTasks()` | `heartbeatTask.cancel(false)`; `scheduler.shutdown()`; `scheduler.awaitTermination(2, SECONDS)` |
| 3 | `transport.FIXSessionHandler` | `closeConnection()` | `handler.getConnection().close()` |

**Flow summary:**  
`startHeartbeatTasks()` → scheduled `heartbeatTick()` → send Heartbeat via `sendSessionMessage`/`sendFromSession` when send idle; send Test Request when recv idle; `sendLogoutAndClose` on Test Request timeout; `stopHeartbeatTasks()` in `closeConnection()`.

---

## 4. Session – Logon (35=A)

### 4.1 Acceptor: first message establishes session and triggers Logon ack

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller | — | Loop: `sessionHandler.processOneMessage()` |
| 2 | `transport.FIXSessionHandler` | `processOneMessage()` | `handler.readMessage()` (see **Section 17 – Framing** and **Section 12 – Tag=value parse**) |
| 3 | `transport.FIXSessionHandler` | `processOneMessage()` | If `sessionId == null`: `sessionId = SessionID.fromMessage(msg)` (see **Section 19 – Session ID**); `heartBtInt = msg.getFieldAsInt(108)`; `state = store.getOrCreate(sessionId, firstSeq+1, firstSeq, heartBtInt)`; `startHeartbeatTasks()` |
| 4 | `transport.FIXSessionHandler` | `processOneMessage()` | Sequence check; `state.incrementExpectedIncoming()`; `persistState()`; dispatch on MsgType |
| 5 | `transport.FIXSessionHandler` | `processOneMessage()` | For Logon (35=A): `response = application.fromAdmin(msg, sessionId)` |
| 6 | `application.LogonAckApplication` | `fromAdmin(message, sessionId)` | `message.copy().reverseRoute()`; set seq 2, SendingTime; return ack |
| 7 | `transport.FIXSessionHandler` | `processOneMessage()` | If `response != null`: `sendFromSession(response)` → Logon ack sent with correct seq (see **Section 8**) |

### 4.2 Initiator: create session then send Logon

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller | — | Before first send: `sessionHandler.createSessionAsInitiator(sessionId, heartBeatIntSec)` |
| 2 | `transport.FIXSessionHandler` | `createSessionAsInitiator(sessionId, heartBeatIntSec)` | `this.sessionId = sessionId`; `state = store.getOrCreate(sessionId, 1, 2, heartBeatIntSec)`; `startHeartbeatTasks()` |
| 3 | Caller | — | Build Logon (35=A); `sessionHandler.sendFromSession(logon)` |
| 4 | `transport.FIXSessionHandler` | `sendFromSession(logon)` | Seq 1 assigned; persisted; written (see **Section 8** and **Section 9**) |

**Flow summary:**  
**Acceptor:** `processOneMessage()` → `readMessage()` → `SessionID.fromMessage(msg)` → `store.getOrCreate(...)` → `startHeartbeatTasks()` → sequence/state update → `LogonAckApplication.fromAdmin()` → `sendFromSession(response)`.  
**Initiator:** `createSessionAsInitiator()` → `store.getOrCreate(sessionId, 1, 2, heartBtIntSec)` → `startHeartbeatTasks()`; then `sendFromSession(logon)`.

---

## 5. Session – Logout (35=5)

### 5.1 Incoming Logout (peer sent Logout)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `processOneMessage()` | MsgType is Logout → `handleLogoutReceived(msg)` |
| 2 | `transport.FIXSessionHandler` | `handleLogoutReceived(msg)` | `loggedOut = true`; if !logoutSent: build Logout, `sendFromSession(logout)`; flush; `closeConnection()` |
| 3 | `transport.FIXSessionHandler` | `closeConnection()` | `stopHeartbeatTasks()`; `handler.getConnection().close()` |
| 4 | `processOneMessage()` | — | Returns `false` (session ends) |

### 5.2 Outgoing Logout (we send Logout and close)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller or `heartbeatTick()` | `sendLogoutAndClose(reason)` | e.g. sequence error or heartbeat timeout |
| 2 | `transport.FIXSessionHandler` | `sendLogoutAndClose(reason)` | `loggedOut = true`; if !logoutSent && state != null: build Logout (optional Text), `sendFromSession(logout)`; flush; `closeConnection()` |
| 3 | Same as 5.1 | `closeConnection()` | Stop heartbeats; close connection |

**Flow summary:**  
**Incoming:** `processOneMessage()` → `handleLogoutReceived()` → `sendFromSession(logout)` → `closeConnection()` → `stopHeartbeatTasks()` + `connection.close()`.  
**Outgoing:** `sendLogoutAndClose(reason)` → `sendFromSession(logout)` → `closeConnection()`.

---

## 6. Session – Heartbeats (35=0)

### 6.1 Sending Heartbeat (idle send)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `heartbeatTick()` | `sendIdleMs >= heartBtMs` → `sendSessionMessage(MsgType.HEARTBEAT, null)` |
| 2 | `transport.FIXSessionHandler` | `sendSessionMessage(HEARTBEAT, null)` | New FIXMessage (35=0); `sendFromSession(msg)` |
| 3 | `transport.FIXSessionHandler` | `sendFromSession(msg)` | Seq, persist, write (see **Section 8**, **Section 9**) |

### 6.2 Receiving Heartbeat (activity)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `processOneMessage()` | Already set `lastReceivedTimeMillis`; `pendingTestReqId = null`; sequence/state update |
| 2 | `transport.FIXSessionHandler` | `processOneMessage()` | If MsgType HEARTBEAT: return `true` (no application callback; counts as activity) |

**Flow summary:**  
**Send:** `heartbeatTick()` → `sendSessionMessage(HEARTBEAT, null)` → `sendFromSession()`.  
**Receive:** `processOneMessage()` updates `lastReceivedTimeMillis` and clears `pendingTestReqId`; HEARTBEAT branch returns `true`.

---

## 7. Session – Test Request (35=1)

### 7.1 Respond to incoming Test Request (Heartbeat with TestReqID)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `processOneMessage()` | MsgType TEST_REQUEST → `handleTestRequest(msg)` |
| 2 | `transport.FIXSessionHandler` | `handleTestRequest(msg)` | `testReqId = msg.getField(FixTags.TEST_REQ_ID)`; build Heartbeat (35=0) with same TestReqID (112); `sendFromSession(hb)` |

### 7.2 Send Test Request (receive timeout)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `heartbeatTick()` | `recvIdleMs >= recvTimeoutMs` and `pendingTestReqId == null` |
| 2 | `transport.FIXSessionHandler` | `heartbeatTick()` | `pendingTestReqId = UUID`; build Test Request (35=1) with TestReqID; `sendFromSession(tr)` |
| 3 | Later tick | `heartbeatTick()` | If `pendingTestReqId != null` and no response in time: `sendLogoutAndClose("Heartbeat timeout")` |

**Flow summary:**  
**Respond:** `processOneMessage()` → `handleTestRequest(msg)` → Heartbeat(TestReqID) → `sendFromSession()`.  
**Send:** `heartbeatTick()` → build Test Request → `sendFromSession(tr)`; timeout path → `sendLogoutAndClose()`.

---

## 8. Session – Sequence number tracking

### 8.1 Outgoing: assign and persist

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `sendFromSession(message)` | Under writeLock: `seq = state.getAndIncrementOutgoing()` |
| 2 | `session.SessionState` | `getAndIncrementOutgoing()` | `nextOutgoingSeqNum.getAndIncrement()` |
| 3 | `transport.FIXSessionHandler` | `sendFromSession(message)` | `message.setMsgSeqNum(seq)`; set SendingTime; `ensureHeader(message)`; `handler.buildRaw(message)`; `outboundStore.save(...)`; `store.save(sessionId, state)`; `handler.writeRaw(raw)`; `lastSentTimeMillis = now` |
| 4 | `session.store.SessionStore` | `save(sessionId, state)` | Persist state (e.g. `InMemorySessionStore` / `H2SessionStore`) |

### 8.2 Incoming: validate and advance expected

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `processOneMessage()` | `seq = msg.getMsgSeqNum()`; `expected = state.getNextExpectedIncomingSeqNum()` |
| 2 | `transport.FIXSessionHandler` | `processOneMessage()` | If seq < expected: duplicate/Logout path. If seq > expected: `sendResendRequest(expected, 0)`. If seq == expected: |
| 3 | `transport.FIXSessionHandler` | `processOneMessage()` | `state.incrementExpectedIncoming()`; `persistState()` |
| 4 | `session.SessionState` | `incrementExpectedIncoming()` | `nextExpectedIncomingSeqNum.incrementAndGet()` |
| 5 | `transport.FIXSessionHandler` | `persistState()` | `store.save(sessionId, state)` |

**Flow summary:**  
**Outgoing:** `sendFromSession()` → `SessionState.getAndIncrementOutgoing()` → set MsgSeqNum, build, `outboundStore.save()`, `store.save()`, `handler.writeRaw()`.  
**Incoming:** `processOneMessage()` → compare seq to `state.getNextExpectedIncomingSeqNum()` → `state.incrementExpectedIncoming()` → `persistState()` → `store.save()`.

---

## 9. Session – Outbound message store

### 9.1 Save before send

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `sendFromSession(message)` | After building raw: `outboundStore.save(sessionId, seq, raw, sendingTimeStr, msgType)` |
| 2 | `session.store.OutboundMessageStore` | `save(...)` | Implementation (e.g. `H2OutboundMessageStore`) persists to DB; `NoOpOutboundMessageStore` no-op |

### 9.2 Resend / gap fill use

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | For each seq in range: `outboundStore.findBySessionAndSeq(sessionId, seq)` |
| 2 | `session.store.OutboundMessageStore` | `findBySessionAndSeq(...)` | Returns `Optional<OutboundMessageRecord>` (raw + sendingTime) |
| 3 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | If present: `sendReplay(record)`; if absent: add to missing list; then `outboundStore.getLastSentSeqNum(sessionId)` when EndSeqNo=0 |
| 4 | `session.store.OutboundMessageStore` | `getLastSentSeqNum(sessionId)` | Returns max seq for session (e.g. for ResendRequest EndSeqNo=0) |

**Flow summary:**  
**Save:** `sendFromSession()` → `outboundStore.save(sessionId, seq, raw, sendingTime, msgType)`.  
**Resend:** `handleResendRequest()` → `outboundStore.findBySessionAndSeq()` / `getLastSentSeqNum()`; replay or gap fill (see **Section 10**, **Section 11**).

---

## 10. Session – Resend Request (35=2)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `processOneMessage()` | MsgType RESEND_REQUEST → `handleResendRequest(msg)` |
| 2 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | `beginSeqNo` / `endSeqNo` from msg (if EndSeqNo=0: `outboundStore.getLastSentSeqNum(sessionId)`); validate range |
| 3 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | For seq in [beginSeqNo..endSeqNo]: `outboundStore.findBySessionAndSeq(sessionId, seq)` |
| 4 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | If present: `sendReplay(record)` (see below); else add seq to `missing` |
| 5 | `transport.FIXSessionHandler` | `sendReplay(record)` | `parserForReplay.parse(record.getRawMessage(), false)`; set PossDupFlag=Y, OrigSendingTime; `handler.buildRaw(replayed)`; `handler.writeRaw(raw)` (no seq increment) |
| 6 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | `coalesceGaps(missing)` → for each range: `sendGapFill(newSeqNo)` (see **Section 11**) |

**Flow summary:**  
`processOneMessage()` → `handleResendRequest(msg)` → for each seq: `outboundStore.findBySessionAndSeq()` → if found `sendReplay(record)` (parse, set 43/122/52, buildRaw, writeRaw); if missing → `coalesceGaps()` → `sendGapFill(newSeqNo)`.

---

## 11. Session – Gap fill (35=4)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXSessionHandler` | `handleResendRequest(msg)` | For each contiguous gap range from `coalesceGaps(missing)`: `newSeqNo = range[1] + 1`; `sendGapFill(newSeqNo)` |
| 2 | `transport.FIXSessionHandler` | `sendGapFill(newSeqNo)` | Build FIXMessage: MsgType SEQUENCE_RESET (35=4), GapFillFlag=Y, NewSeqNo=newSeqNo; `sendFromSession(gapFill)` |
| 3 | `transport.FIXSessionHandler` | `sendFromSession(gapFill)` | New outgoing seq assigned; persisted; written (Gap Fill consumes one sequence number) |

**Flow summary:**  
`handleResendRequest()` → `coalesceGaps(missing)` → for each range `sendGapFill(newSeqNo)` → build Sequence Reset (35=4) with GapFillFlag=Y and NewSeqNo → `sendFromSession()`.

---

## 12. Parsing – Tag=value parse

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller (e.g. `FIXConnectionHandler`) | `readMessage()` | Has raw string; calls `parser.parse(raw)` |
| 2 | `parser.FIXParser` | `parse(rawMessage)` or `parse(rawMessage, validate)` | `detectDelimiter(rawMessage)` |
| 3 | `parser.FIXParser` | `splitIntoFields(rawMessage, delimiter)` | `rawMessage.split(Pattern.quote(String.valueOf(delimiter)))` |
| 4 | `parser.FIXParser` | `parse(...)` | For each field string: `parseField(fieldStr)` |
| 5 | `parser.FIXParser` | `parseField(fieldStr)` | Find `=`; tag = Integer before `=`, value = after; tag must be > 0; return `Map.Entry<tag, value>` |
| 6 | `parser.FIXParser` | `parse(...)` | `message.setField(field.getKey(), field.getValue())` |
| 7 | `core.FIXMessage` | `setField(tag, value)` | Store in internal map (tag → value) |
| 8 | `parser.FIXParser` | `parse(...)` | If validate: `validateMessage(message, rawMessage, delimiter)`; return `message` |

**Flow summary:**  
`FIXConnectionHandler.readMessage()` → `FIXParser.parse(raw)` → `detectDelimiter` → `splitIntoFields` → for each field `parseField` → `FIXMessage.setField` → *optionally* `validateMessage` → return `FIXMessage`.

---

## 13. Parsing – Basic field validation

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `parser.FIXParser` | `parseField(fieldStr)` | Tag must be numeric and > 0; else `FIXParseException` |
| 2 | `parser.FIXParser` | `validateMessage(message, rawMessage, delimiter)` | Check required tags 8, 9, 35, 10 present; call `validateFieldOrder(rawMessage, delimiter)`; `validateChecksum(rawMessage)`; `validateBodyLength(...)` |
| 3 | `parser.FIXParser` | `validateFieldOrder(...)` | Enforce 8 first, 9 second, 35 third, 10 last |

**Flow summary:**  
`parseField`: tag > 0. `validateMessage`: required tags + `validateFieldOrder` + `validateChecksum` + body length.

---

## 14. Parsing – Checksum validation

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `parser.FIXParser` | `validateMessage(...)` | Calls `validateChecksum(rawMessage)` |
| 2 | `parser.FIXParser` | `validateChecksum(rawMessage)` | Locate "10=" in raw; compute expected checksum on content before "10="; compare to value in message |
| 3 | `parser.ChecksumCalculator` | `verify(rawMessage)` | Sum bytes before "10=" mod 256; format 3-digit; compare to Tag 10 value; return boolean / throw on mismatch |

**Flow summary:**  
`FIXParser.validateMessage()` → `validateChecksum(rawMessage)` → `ChecksumCalculator.verify(rawMessage)` (sum bytes mod 256, compare to Tag 10).

---

## 15. Parsing – Required tags

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| Parser | `parser.FIXParser` | `validateMessage(...)` | Checks presence of BeginString (8), BodyLength (9), MsgType (35), CheckSum (10); order via `validateFieldOrder` |
| Builder | Caller of build | `FIXConnectionHandler.buildRaw(message)` or `writeMessage(message)` | → `FIXBuilder.build(message, delimiter)` |
| | `parser.FIXBuilder` | `build(message, delimiter)` | `validateRequiredFields(message)` |
| | `parser.FIXBuilder` | `validateRequiredFields(message)` | MsgType (35), SenderCompID (49), TargetCompID (56), MsgSeqNum (34), SendingTime (52) must be present; else `IllegalArgumentException` |

**Flow summary:**  
**Parse:** `validateMessage` checks 8, 9, 35, 10 and order. **Build:** `FIXBuilder.build()` → `validateRequiredFields(message)` for 35, 49, 56, 34, 52.

---

## 16. Parsing – Internal object (FIXMessage)

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `parser.FIXParser` | `parse(...)` | `FIXMessage message = new FIXMessage()` |
| 2 | `parser.FIXParser` | `parse(...)` | For each parsed field: `message.setField(tag, value)` |
| 3 | `core.FIXMessage` | `setField(tag, value)` | Stores in `LinkedHashMap<Integer, String>`; getters include `getMsgType()`, `getField(FixTags.XXX)`, `getFieldAsInt`, `getSenderCompID()`, etc. |

**Flow summary:**  
`FIXParser.parse()` creates one `FIXMessage`, fills it via `setField(tag, value)` for each parsed field; callers use `FIXMessage` getters/setters.

---

## 17. Messaging – Framing

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | `transport.FIXConnectionHandler` | `readMessage()` | `InputStream in = connection.getInputStream()`; `raw = framer.readMessage(in)` |
| 2 | `parser.MessageFramer` | `readMessage(InputStream input)` | Loop: read bytes into buffer until at least MIN_HEADER_BYTES |
| 3 | `parser.MessageFramer` | `readMessage(...)` | Check buffer starts with "8="; `messageLength = FIXParser.computeMessageLength(prefix)` |
| 4 | `parser.FIXParser` | `computeMessageLength(String rawMessage)` | `detectDelimiterStatic`; find body start; parse BodyLength (9); return bodyStart + bodyLength + TRAILER_LENGTH (or -1 if incomplete) |
| 5 | `parser.MessageFramer` | `readMessage(...)` | If length < 0: read more. Once length known, read until `length` bytes available; extract one message string; remove from buffer; return string |
| 6 | `transport.FIXConnectionHandler` | `readMessage()` | If raw != null: `return parser.parse(raw)` |

**Flow summary:**  
`FIXConnectionHandler.readMessage()` → `connection.getInputStream()` → `MessageFramer.readMessage(in)` → read until "8=" + enough bytes → `FIXParser.computeMessageLength(prefix)` → read to full length → return one raw message → `FIXParser.parse(raw)`.

---

## 18. Messaging – Build raw FIX

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller | — | `handler.buildRaw(message)` or `handler.writeMessage(message)` |
| 2 | `transport.FIXConnectionHandler` | `buildRaw(message)` | `builder.build(message, delimiter)` |
| 3 | `parser.FIXBuilder` | `build(message, delimiter)` | `validateRequiredFields(message)`; `body = buildBody(message, delimiter)`; `header = buildHeader(beginString, body.length(), delimiter)`; `headerAndBody = header + body` |
| 4 | `parser.FIXBuilder` | `build(...)` | `checksum = ChecksumCalculator.calculate(headerAndBody)`; `trailer = buildTrailer(checksum, delimiter)`; return `headerAndBody + trailer` |
| 5 | `parser.ChecksumCalculator` | `calculate(messageContent)` | Bytes of headerAndBody; sum mod 256; format 3-digit string |
| 6 | `transport.FIXConnectionHandler` | `writeMessage(message)` | If used: `writeRaw(raw)` → `connection.getOutputStream().write(bytes)`; flush |

**Flow summary:**  
`FIXConnectionHandler.buildRaw(message)` → `FIXBuilder.build(message, delimiter)` → `validateRequiredFields` → `buildBody` / `buildHeader` → `ChecksumCalculator.calculate(headerAndBody)` → `buildTrailer` → return full raw string. Write path: `writeMessage` → `build` → `writeRaw` → `OutputStream.write` + flush.

---

## 19. Session ID – From message

| Step | Class | Method | Next / Effect |
|------|--------|--------|----------------|
| 1 | Caller (e.g. `FIXSessionHandler.processOneMessage()`) | — | Has `FIXMessage msg`; needs SessionID |
| 2 | `session.SessionID` | `fromMessage(FIXMessage message)` | `sender = message.getField(FixTags.SENDER_COMP_ID)`; `target = message.getField(FixTags.TARGET_COMP_ID)` |
| 3 | `session.SessionID` | `fromMessage(...)` | `return new SessionID(sender != null ? sender : "", target != null ? target : "")` |

**Flow summary:**  
`SessionID.fromMessage(message)` → `message.getField(49)`, `message.getField(56)` → `new SessionID(sender, target)`.

---

## Cross-reference to FIX_IMPLEMENTATION_STATUS.md

| Section 5.1 row | This document section |
|------------------|------------------------|
| Network – TCP connection management | **§1** |
| Network – Socket management | **§2** |
| Network – Heartbeat monitoring | **§3** |
| Session – Logon (35=A) | **§4** |
| Session – Logout (35=5) | **§5** |
| Session – Heartbeats (35=0) | **§6** |
| Session – Test Request (35=1) | **§7** |
| Session – Sequence number tracking | **§8** |
| Session – Outbound message store | **§9** |
| Session – Resend Request (35=2) | **§10** |
| Session – Gap fill (35=4) | **§11** |
| Parsing – Tag=value parse | **§12** |
| Parsing – Basic field validation | **§13** |
| Parsing – Checksum validation | **§14** |
| Parsing – Required tags | **§15** |
| Parsing – Internal object | **§16** |
| Messaging – Framing | **§17** |
| Messaging – Build raw FIX | **§18** |
| Session ID – From message | **§19** |
