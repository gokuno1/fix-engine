# FIX Protocol Engine

[![Java Version](https://img.shields.io/badge/Java-11-orange.svg)](https://openjdk.java.net/projects/jdk/11/)
[![FIX Version](https://img.shields.io/badge/FIX-4.4-blue.svg)](https://www.fixtrading.org/standards/fix-4-4/)
[![License](https://img.shields.io/badge/License-AGPL-Logo.svg)](LICENSE)

An educational implementation of the **FIX (Financial Information eXchange) Protocol 4.4** built from scratch in Java.

## 🎯 Purpose

This project is designed to provide a deep understanding of how the FIX protocol works in real-world trading systems by implementing it from the ground up, without relying on existing FIX libraries like QuickFIX/J.

## 📚 What is FIX Protocol?

FIX (Financial Information eXchange) is the de facto messaging standard for electronic trading in global financial markets. It enables:

- Real-time order routing between buy-side and sell-side firms
- Trade execution reporting
- Market data distribution
- Post-trade processing

For a complete explanation, see [FIX Protocol Theory](docs/FIX_PROTOCOL_THEORY.md).

## Why implement FIX 4.4?

#### What the industry actually uses
Most equities/derivatives order flow (order entry, execution reports, allocation) still runs on FIX 4.2 / 4.4 (tag=value). Venues, sell-side, and buy-side often require FIX 4.4 for connectivity. FIXML is used more in specific areas (e.g. post-trade, regulatory reporting, some OTC workflows), not as the main replacement for FIX 4.4 order flow.
#### Performance and latency
Tag=value is compact and fast to parse and serialize. XML is larger and heavier. For low-latency trading, FIX 4.4 (or binary variants like FAST) is preferred; FIXML is rarely used on the hot path.
#### Ecosystem and interoperability
Brokers, exchanges, and vendors expose FIX 4.4 sessions. Implementing FIX 4.4 means you can connect to that existing ecosystem. FIXML connectivity is less universal for order flow.
#### Simplicity and maturity
FIX 4.4 spec and tag=value parsing are well understood; tooling and documentation are abundant. Implementing it is a known problem. FIXML adds XML schemas and tooling on top.
#### Learning and reuse
Understanding FIX 4.4 (header/body/trailer, tags, message types, session vs application) teaches you the same concepts that underpin FIXML and other FIX variants. The semantics (message types, tags, code sets) are shared; only the syntax (tag=value vs XML) differs.
#### When FIXML is used
Post-trade and regulatory reporting (e.g. some MiFID II / regulatory flows).
When the counterparty or regulator explicitly requires XML/FIXML.
Internal or batch-oriented systems where human readability and XML tooling matter more than microsecond latency.
#### Summary
FIXML = newer XML standard in the FIX family; not the dominant format for real-time order flow.
FIX 4.4 = dominant tag=value protocol for live trading; lower latency, widely required by venues and brokers, and well supported.
So implementing FIX 4.4 is about connecting to real-world order flow and keeping latency low; choosing FIX 4.4 in your project aligns with how most trading systems still operate today.

## 🏗️ Project Structure

```
fix-engine/
├── pom.xml                          # Maven build configuration
├── README.md                        # This file
│
├── src/main/java/com/fixprotocol/
│   ├── core/                        # Core data structures
│   │   ├── FIXMessage.java          # FIX message representation
│   │   ├── FIXField.java            # Individual field
│   │   └── FIXGroup.java            # Repeating groups
│   │
│   ├── constants/                   # FIX constants and enums
│   │   ├── FixTags.java             # Tag number constants
│   │   ├── MsgType.java             # Message types
│   │   ├── Side.java                # Buy/Sell
│   │   ├── OrdType.java             # Order types
│   │   ├── OrdStatus.java           # Order statuses
│   │   ├── ExecType.java            # Execution types
│   │   └── TimeInForce.java         # Time in force values
│   │
│   ├── parser/                      # Message parsing
│   │   ├── FIXParser.java           # Parse raw → FIXMessage
│   │   ├── FIXBuilder.java          # Build FIXMessage → raw
│   │   └── ChecksumCalculator.java  # Checksum operations
│   │
│   ├── validation/                  # Message validation
│   │   ├── MessageValidator.java
│   │   └── FieldValidator.java
│   │
│   ├── session/                     # Session management
│   │   ├── SessionID.java           # Session identifier
│   │   ├── SessionState.java        # Session state enum
│   │   ├── SessionSettings.java     # Session configuration
│   │   ├── FIXSession.java          # Session handler
│   │   └── HeartbeatMonitor.java    # Heartbeat management
│   │
│   ├── transport/                   # Network layer
│   │   ├── FIXAcceptor.java         # Server (accepts connections)
│   │   └── FIXInitiator.java        # Client (initiates connections)
│   │
│   ├── store/                       # Message persistence
│   │   ├── MessageStore.java        # Interface
│   │   └── InMemoryMessageStore.java
│   │
│   └── application/                 # Application layer
│       └── FIXApplication.java      # Business logic interface
│
├── src/main/resources/
│   └── logback.xml                  # Logging configuration
│
├── src/test/java/com/fixprotocol/   # Unit tests
│
├── examples/                        # Example applications
│
└── docs/                            # Documentation
    └── FIX_PROTOCOL_THEORY.md       # FIX protocol concepts
```

## 🚀 Getting Started

### Prerequisites

- Java 11 or higher
- Maven 3.8 or higher

### Build

```bash
# Clone the repository
git clone <repository-url>
cd fix-engine

# Build the project
mvn clean install

# Run tests
mvn test
```

### Run Examples

```bash
# Run a specific example
mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient"
```

## 📖 Implementation Phases

### Phase 1: Message Layer ✅
- [x] Project setup
- [ ] FIXMessage class
- [ ] FIXParser (raw string → object)
- [ ] FIXBuilder (object → raw string)
- [ ] Checksum calculation
- [ ] Body length calculation

### Phase 2: Session Layer 🔲
- [ ] Session state machine
- [ ] Logon/Logout handling
- [ ] Heartbeat mechanism
- [ ] Sequence number tracking
- [ ] Gap detection and recovery

### Phase 3: Transport Layer 🔲
- [ ] TCP Acceptor (server)
- [ ] TCP Initiator (client)
- [ ] Message framing
- [ ] Connection management

### Phase 4: Application Layer 🔲
- [ ] Application interface
- [ ] Order message handling
- [ ] Execution report handling
- [ ] Sample trading application

## 📝 Documentation

- [FIX Protocol Theory](docs/FIX_PROTOCOL_THEORY.md) - Complete theory and concepts
- [Message Layer Design](docs/MESSAGE_LAYER.md) - Detailed design (coming soon)
- [Session Layer Design](docs/SESSION_LAYER.md) - Detailed design (coming soon)

## 🧪 Testing

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=FIXParserTest

# Run with coverage
mvn test jacoco:report
```

## 📊 Message Examples

### New Order Single (35=D)
```
8=FIX.4.4|9=140|35=D|49=CLIENT|56=BROKER|34=2|52=20260206-10:00:00|
11=ORD001|21=1|55=AAPL|54=1|60=20260206-10:00:00|38=100|40=2|44=150.50|59=0|10=XXX|
```

### Execution Report (35=8)
```
8=FIX.4.4|9=180|35=8|49=BROKER|56=CLIENT|34=2|52=20260206-10:00:01|
37=BROKER123|17=EXEC001|150=F|39=2|11=ORD001|55=AAPL|54=1|38=100|44=150.50|
32=100|31=150.50|14=100|6=150.50|151=0|10=XXX|
```

## 🤝 Contributing

This is an educational project. Feel free to:
- Submit issues for bugs or questions
- Propose improvements
- Add more test cases

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🔗 References

- [FIX Trading Community](https://www.fixtrading.org/)
- [FIX 4.4 Specification](https://www.fixtrading.org/standards/fix-4-4/)
- [FIX Protocol Wikipedia](https://en.wikipedia.org/wiki/Financial_Information_eXchange)

---

**Note**: This is an educational implementation and is NOT intended for production use. For production systems, consider using established libraries like [QuickFIX/J](https://www.quickfixj.org/).
