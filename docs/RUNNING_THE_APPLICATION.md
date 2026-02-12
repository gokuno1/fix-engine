# Running the FIX Application

This guide explains how to set up your environment, build the project, and run the **SimpleServer** and **SimpleClient** for a quick demonstration of the FIX session layer (Logon, heartbeats, Test Request, Logout).

---

## 1. Prerequisites

| Requirement | Version / Notes |
|-------------|------------------|
| **Java** | 11 or higher (OpenJDK or Oracle JDK) |
| **Maven** | 3.8 or higher |

Verify from a terminal:

```bash
java -version
# Expected: version 11 or higher

mvn -version
# Expected: Apache Maven 3.8+
```

---

## 2. Build the Project

From the project root (directory containing `pom.xml`):

```bash
cd /path/to/FIX
mvn clean install
```

This compiles the code, runs tests, and installs the artifact. To skip tests:

```bash
mvn clean install -DskipTests
```

---

## 3. Run the Demo (Server + Client)

The demo consists of two processes: a **server** that accepts one FIX connection and a **client** that connects and performs Logon, heartbeats, and optional Logout.

### Step 1: Start the Server

In a **first terminal**:

```bash
cd /path/to/FIX
mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleServer"
```

- The server listens on port **9876** by default.
- You should see: `Starting FIX server on port 9876 ... Waiting for one connection...`
- Leave this terminal running.

**Custom port (optional):**

```bash
mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleServer" -Dexec.args="9999"
```

### Step 2: Start the Client

In a **second terminal**:

```bash
cd /path/to/FIX
mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient"
```

- The client connects to **localhost:9876**, sends Logon, then runs for **10 seconds** by default while processing Logon ack, heartbeats, and any Test Request/response.
- After 10 seconds it sends Logout and exits.

**Custom host and port:**

```bash
mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient" -Dexec.args="localhost 9876"
```

**Custom host, port, and run duration (seconds):**

```bash
mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient" -Dexec.args="localhost 9876 15"
```

### Step 3: What You Should See

- **Server terminal:** After the client connects, you should see "Client connected from ..." and then log lines for session activity (e.g. Logon, heartbeats). When the client sends Logout, the server sends a Logout response and closes the connection; "Session ended. Connection closed."
- **Client terminal:** "Connected to server.", "Logon sent. Waiting for Logon ack...", then after the chosen duration "Sending Logout after Xs demo run." and exit.

---

## 4. Summary of Commands

| Action | Command |
|--------|--------|
| Build | `mvn clean install` |
| Run server (port 9876) | `mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleServer"` |
| Run server (custom port) | `mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleServer" -Dexec.args="9999"` |
| Run client (localhost:9876, 10s) | `mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient"` |
| Run client (host port seconds) | `mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient" -Dexec.args="localhost 9876 15"` |
| Run tests only | `mvn test` |

---

## 5. What the Demo Demonstrates

- **Server:** `FIXAcceptor` listens on a TCP port; accepts one connection; wraps it in `FIXConnectionHandler` and `FIXSessionHandler` with `LogonAckApplication` and an in-memory `SessionStore`; runs a loop calling `processOneMessage()` so that Logon is acknowledged, heartbeats are sent/received, Test Request is answered with Heartbeat, and Logout is handled.
- **Client:** `FIXInitiator` connects to the server; creates session state with `createSessionAsInitiator()`; sends Logon via `sendFromSession()`; then processes incoming messages (Logon ack, heartbeats, etc.) in a loop; optionally sends Logout after a configurable number of seconds.

No database or Spring context is required for this demo; both sides use `InMemorySessionStore`.

---

## 6. Troubleshooting

| Issue | What to check |
|-------|----------------|
| **Port already in use** | Use a different port for the server (e.g. `-Dexec.args="9999"`) and the same port in the client args. |
| **Connection refused (client)** | Ensure the server is started first and listening on the host/port the client uses. |
| **Java version** | Run `java -version` and ensure it is 11+. |
| **Main class not found** | Run `mvn clean install` so that `com.fixprotocol.examples.SimpleServer` and `SimpleClient` are compiled. |

For more on the implementation (session layer, heartbeat monitoring, etc.), see [FIX_IMPLEMENTATION_STATUS.md](FIX_IMPLEMENTATION_STATUS.md).
