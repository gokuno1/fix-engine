# FIX Protocol: Complete Theory & Concepts

> **Financial Information eXchange (FIX) Protocol**  
> The de facto messaging standard for electronic trading in global financial markets.

---

## Table of Contents

1. [Introduction](#1-introduction)
2. [History and Evolution](#2-history-and-evolution)
3. [FIX Architecture](#3-fix-architecture)
4. [Message Structure](#4-message-structure)
5. [Header Fields](#5-header-fields)
6. [Trailer Fields](#6-trailer-fields)
7. [Session Layer](#7-session-layer)
8. [Application Layer](#8-application-layer)
9. [Message Types Reference](#9-message-types-reference)
10. [Order Lifecycle](#10-order-lifecycle)
11. [Field Reference](#11-field-reference)
12. [Checksum Calculation](#12-checksum-calculation)
13. [Body Length Calculation](#13-body-length-calculation)
14. [Timestamps in FIX](#14-timestamps-in-fix)
15. [FIX Versions](#15-fix-versions)
16. [Glossary](#16-glossary)

---

## 1. Introduction

### 1.1 What is FIX Protocol?

The **Financial Information eXchange (FIX)** protocol is an open, standardized messaging format used for real-time electronic exchange of securities transaction information. It serves as the primary communication protocol between:

- **Buy-side firms** (asset managers, hedge funds, institutional investors)
- **Sell-side firms** (broker-dealers, market makers)
- **Exchanges and ECNs** (Electronic Communication Networks)
- **Trading platforms and OMS** (Order Management Systems)

### 1.2 What Problem Does FIX Solve?

#### Before FIX (Pre-1992)

```
┌─────────────┐     Phone/Fax/Telex    ┌─────────────┐
│  Buy-Side   │ ←─────────────────────→ │  Sell-Side  │
│  (Investor) │     Manual Process      │  (Broker)   │
└─────────────┘                         └─────────────┘

Problems:
• Slow execution (minutes to hours)
• High error rates from manual entry
• No standardization between firms
• Expensive to maintain multiple interfaces
• Difficult to audit and reconcile
```

#### With FIX Protocol

```
┌─────────────┐      FIX Protocol       ┌─────────────┐
│  Buy-Side   │ ←─────────────────────→ │  Sell-Side  │
│  (Investor) │   Standardized Format   │  (Broker)   │
└─────────────┘   Electronic/Real-time  └─────────────┘

Benefits:
• Sub-second execution
• Automated, error-free processing
• Industry-wide standardization
• Single protocol for all counterparties
• Complete audit trail
```

### 1.3 Key Characteristics

| Characteristic | Description |
|----------------|-------------|
| **Text-based** | Human-readable tag=value format |
| **Platform Independent** | Works on any OS, programming language |
| **Extensible** | Custom fields can be added (tags 5000+) |
| **Reliable** | Built-in sequence numbers and recovery |
| **Widely Adopted** | Used by thousands of firms globally |

---

## 2. History and Evolution

### 2.1 Timeline

| Year | Milestone |
|------|-----------|
| **1992** | FIX protocol created by Fidelity Investments and Salomon Brothers |
| **1995** | FIX 4.0 released - first public version |
| **1998** | FIX 4.1 - Added program trading support |
| **2000** | FIX 4.2 - Most widely adopted version |
| **2001** | FIX 4.3 - Added multi-leg instruments |
| **2003** | FIX 4.4 - Enhanced market data, allocations |
| **2006** | FIX 5.0 - Separated session and application layers |
| **2010** | FIXML introduced (XML-based alternative) |
| **Present** | FIX continues to evolve with crypto and digital assets |

### 2.2 Governance

FIX Protocol is maintained by **FIX Trading Community** (fixtrading.org), a non-profit organization comprising:
- Financial institutions
- Technology vendors
- Exchanges
- Regulatory bodies

---

## 3. FIX Architecture

### 3.1 Three-Layer Architecture

```
┌──────────────────────────────────────────────────────────────────────┐
│                       APPLICATION LAYER                               │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  Business Messages                                              │  │
│  │  • Orders (New, Cancel, Replace)                                │  │
│  │  • Executions (Fills, Partial Fills)                            │  │
│  │  • Market Data (Quotes, Trades)                                 │  │
│  │  • Security Information                                         │  │
│  │  • Allocations and Settlements                                  │  │
│  └────────────────────────────────────────────────────────────────┘  │
├──────────────────────────────────────────────────────────────────────┤
│                        SESSION LAYER                                  │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  Connection Management                                          │  │
│  │  • Logon / Logout                                               │  │
│  │  • Heartbeat Monitoring                                         │  │
│  │  • Sequence Number Tracking                                     │  │
│  │  • Message Recovery (Gap Fill, Resend)                          │  │
│  │  • Session State Management                                     │  │
│  └────────────────────────────────────────────────────────────────┘  │
├──────────────────────────────────────────────────────────────────────┤
│                       TRANSPORT LAYER                                 │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  TCP/IP Socket Connection                                       │  │
│  │  • Reliable, ordered byte stream                                │  │
│  │  • Persistent connection                                        │  │
│  │  • Port: Typically 9876 or custom                               │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

### 3.2 Initiator vs Acceptor

In FIX terminology, there are two roles:

| Role | Description | Typical Entities |
|------|-------------|------------------|
| **Initiator** | Establishes the TCP connection, sends Logon first | Buy-side firms, OMS systems |
| **Acceptor** | Listens for connections, responds to Logon | Brokers, Exchanges, ECNs |

```
┌──────────────┐                              ┌──────────────┐
│   INITIATOR  │                              │   ACCEPTOR   │
│   (Client)   │                              │   (Server)   │
├──────────────┤                              ├──────────────┤
│              │ ──── TCP Connect ──────────→ │              │
│              │ ──── Logon (35=A) ─────────→ │              │
│              │ ←─── Logon (35=A) ────────── │              │
│              │                              │              │
│              │ ←──→ Application Messages ←→ │              │
│              │                              │              │
│              │ ──── Logout (35=5) ────────→ │              │
│              │ ←─── Logout (35=5) ───────── │              │
│              │ ──── TCP Disconnect ───────→ │              │
└──────────────┘                              └──────────────┘
```

### 3.3 Session Identification

A FIX session is uniquely identified by the combination of:

```
SessionID = BeginString + SenderCompID + TargetCompID
                 │              │              │
                 │              │              └── Receiver's identifier
                 │              └── Sender's identifier
                 └── FIX version (e.g., "FIX.4.4")
```

Optional qualifiers:
- **SenderSubID** (Tag 50): Sender's sub-identifier
- **TargetSubID** (Tag 57): Target's sub-identifier
- **SenderLocationID** (Tag 142): Sender's location
- **TargetLocationID** (Tag 143): Target's location

---

## 4. Message Structure

### 4.1 Overview

Every FIX message consists of three parts:

```
┌─────────────────────────────────────────────────────────────────────┐
│                         FIX MESSAGE                                  │
├──────────────┬────────────────────────────────┬─────────────────────┤
│    HEADER    │            BODY                │       TRAILER       │
│  (Required)  │    (Message-specific)          │     (Required)      │
├──────────────┼────────────────────────────────┼─────────────────────┤
│ Tag 8        │ Business fields based on       │ Tag 10              │
│ Tag 9        │ message type (Tag 35)          │ (Checksum)          │
│ Tag 35       │                                │                     │
│ Tag 49       │ Examples:                      │                     │
│ Tag 56       │ • Order fields (35=D)          │                     │
│ Tag 34       │ • Execution fields (35=8)      │                     │
│ Tag 52       │ • Market data (35=W)           │                     │
└──────────────┴────────────────────────────────┴─────────────────────┘
```

### 4.2 Field Format

Each field follows the pattern: `Tag=Value<SOH>`

```
    Tag     Separator    Value    Delimiter (SOH)
     │          │          │           │
     ▼          ▼          ▼           ▼
    35         =          D          \u0001

Components:
• Tag: Numeric identifier (1-99999)
• Separator: Equals sign (=)
• Value: Field data (string, number, date, etc.)
• Delimiter: SOH character (ASCII 1, \u0001)
```

### 4.3 Raw Message Example

```
8=FIX.4.4|9=176|35=D|49=BUYER|56=SELLER|34=2|52=20260206-10:00:00.000|
11=ORD001|21=1|55=AAPL|54=1|60=20260206-10:00:00.000|38=100|40=2|44=150.50|
59=0|10=128|
```

> **Note**: The `|` character shown above represents the SOH delimiter (ASCII 1).  
> In actual transmission, this is the non-printable character `\u0001`.

### 4.4 Message Breakdown

```
HEADER:
├── 8=FIX.4.4          → BeginString (FIX version)
├── 9=176              → BodyLength (bytes in body)
├── 35=D               → MsgType (New Order Single)
├── 49=BUYER           → SenderCompID
├── 56=SELLER          → TargetCompID
├── 34=2               → MsgSeqNum
└── 52=20260206-10:00:00.000 → SendingTime

BODY:
├── 11=ORD001          → ClOrdID (Client Order ID)
├── 21=1               → HandlInst (Automated)
├── 55=AAPL            → Symbol
├── 54=1               → Side (Buy)
├── 60=20260206-10:00:00.000 → TransactTime
├── 38=100             → OrderQty
├── 40=2               → OrdType (Limit)
├── 44=150.50          → Price
└── 59=0               → TimeInForce (Day)

TRAILER:
└── 10=128             → CheckSum
```

---

## 5. Header Fields

The header contains administrative fields required for all messages.

### 5.1 Required Header Fields

| Tag | Name | Description | Example |
|-----|------|-------------|---------|
| **8** | BeginString | FIX version identifier | `FIX.4.4` |
| **9** | BodyLength | Length of message body in bytes | `176` |
| **35** | MsgType | Type of message | `D`, `8`, `A` |
| **49** | SenderCompID | Sender's firm identifier | `FUND_ABC` |
| **56** | TargetCompID | Receiver's firm identifier | `BROKER_XYZ` |
| **34** | MsgSeqNum | Message sequence number | `1`, `2`, `3`... |
| **52** | SendingTime | Time message was sent (UTC) | `20260206-10:00:00` |

### 5.2 Optional Header Fields

| Tag | Name | Description | Example |
|-----|------|-------------|---------|
| **43** | PossDupFlag | Possible duplicate | `Y` or `N` |
| **97** | PossResend | Possible resend | `Y` or `N` |
| **50** | SenderSubID | Sender's sub-identifier | `TRADER1` |
| **57** | TargetSubID | Target's sub-identifier | `DESK_A` |
| **122** | OrigSendingTime | Original sending time (for resends) | `20260206-09:59:00` |

### 5.3 Field Order in Header

Fields MUST appear in this exact order:

```
1. Tag 8  (BeginString)   ─┐
2. Tag 9  (BodyLength)     │ Always first three,
3. Tag 35 (MsgType)       ─┘ in this exact order

4. Other header fields (any order)
   - Tag 49 (SenderCompID)
   - Tag 56 (TargetCompID)
   - Tag 34 (MsgSeqNum)
   - Tag 52 (SendingTime)
   - etc.
```

---

## 6. Trailer Fields

The trailer contains validation fields.

### 6.1 Trailer Fields

| Tag | Name | Description | Format |
|-----|------|-------------|--------|
| **10** | CheckSum | Message integrity check | 3-digit string (e.g., `128`) |

### 6.2 Optional Trailer Fields

| Tag | Name | Description |
|-----|------|-------------|
| **89** | Signature | Digital signature |
| **93** | SignatureLength | Length of signature |

> **Important**: Tag 10 (CheckSum) MUST always be the last field in the message.

---

## 7. Session Layer

The session layer manages the FIX connection lifecycle.

### 7.1 Session States

```
                        ┌─────────────────┐
                        │   DISCONNECTED  │
                        └────────┬────────┘
                                 │ TCP Connect
                                 ▼
                        ┌─────────────────┐
                        │   CONNECTED     │
                        └────────┬────────┘
                                 │ Send/Receive Logon
                                 ▼
                        ┌─────────────────┐
                        │   LOGON SENT    │ (Initiator)
                        │   or            │
                        │   LOGON RECV    │ (Acceptor)
                        └────────┬────────┘
                                 │ Logon Acknowledged
                                 ▼
                        ┌─────────────────┐
         ┌──────────────│     ACTIVE      │──────────────┐
         │              │   (In Session)  │              │
         │              └────────┬────────┘              │
         │                       │                       │
    Heartbeats              Application              Logout
    Test Requests           Messages                 Request
         │                       │                       │
         └───────────────────────┴───────────────────────┘
                                 │
                                 ▼
                        ┌─────────────────┐
                        │  LOGOUT SENT    │
                        └────────┬────────┘
                                 │ Logout Acknowledged
                                 ▼
                        ┌─────────────────┐
                        │   DISCONNECTED  │
                        └─────────────────┘
```

### 7.2 Logon Process

```
  Initiator                                    Acceptor
      │                                            │
      │ ──────── TCP CONNECT ─────────────────────▶│
      │                                            │
      │ ──────── LOGON (35=A) ───────────────────▶ │
      │          • SenderCompID=CLIENT             │
      │          • TargetCompID=SERVER             │
      │          • EncryptMethod=0                 │
      │          • HeartBtInt=30                   │
      │                                            │
      │ ◀─────── LOGON (35=A) ──────────────────── │
      │          • SenderCompID=SERVER             │  Session
      │          • TargetCompID=CLIENT             │  Established
      │          • EncryptMethod=0                 │
      │          • HeartBtInt=30                   │
      │                                            │
      │        [SESSION ACTIVE - Ready for         │
      │         Application Messages]              │
      │                                            │
```

**Logon Message Fields:**

| Tag | Name | Description |
|-----|------|-------------|
| **98** | EncryptMethod | Encryption method (0=None) |
| **108** | HeartBtInt | Heartbeat interval in seconds |
| **141** | ResetSeqNumFlag | Reset sequence numbers (Y/N) |
| **553** | Username | Optional username |
| **554** | Password | Optional password |

### 7.3 Heartbeat Mechanism

Heartbeats ensure the connection is alive and detect network failures.

```
  Client                                       Server
      │                                            │
      │────────── Heartbeat (35=0) ───────────────▶│
      │          [Every HeartBtInt seconds]        │
      │                                            │
      │◀────────── Heartbeat (35=0) ───────────────│
      │          [Every HeartBtInt seconds]        │
      │                                            │
      
  If no message received for (HeartBtInt + reasonable transmission time):
  
      │                                            │
      │────────── Test Request (35=1) ────────────▶│
      │          TestReqID="TEST123"               │
      │                                            │
      │◀────────── Heartbeat (35=0) ───────────────│
      │          TestReqID="TEST123"               │
      │                                            │
      
  If still no response → Consider connection dead, disconnect
```

### 7.4 Sequence Numbers

Every message has a unique, incrementing sequence number.

#### Purpose
- **Detect missing messages** (gaps)
- **Prevent duplicates**
- **Enable message recovery**

#### Rules
1. Sequence numbers start at 1 for each session
2. Increment by 1 for each message sent
3. Incoming and outgoing sequences tracked separately
4. Typically reset daily (configurable)

```
  Client                                       Server
  (OutSeq=1)                                  (OutSeq=1)
      │                                            │
  [1] │────────── Logon ─────────────────────────▶│ [Expects 1] ✓
      │                                            │
  [2] │◀────────── Logon ─────────────────────────│ [1]
      │                                            │
  [2] │────────── New Order ─────────────────────▶│ [Expects 2] ✓
      │                                            │
  [3] │◀────────── Execution ─────────────────────│ [2]
      │                                            │
  [3] │────────── New Order ─────────────────────▶│ [Expects 3] ✓
      │                                            │
```

### 7.5 Gap Detection and Recovery

When a sequence gap is detected:

```
  Client                                       Server
      │                                            │
  [3] │────────── Order ─────────────────────────▶│ [Expects 3] ✓
      │                                            │
  [4] │────────── Order ──────── LOST ────────────│
      │                                            │
  [5] │────────── Order ─────────────────────────▶│ [Expects 4, Got 5!]
      │                                            │  GAP DETECTED!
      │                                            │
      │◀────────── Resend Request (35=2) ─────────│
      │          BeginSeqNo=4                      │
      │          EndSeqNo=4                        │
      │                                            │
  [4] │────────── Order (PossDupFlag=Y) ─────────▶│ [Resent]
      │                                            │
      │                                            │  Now process 4, then 5
```

**Key Recovery Messages:**

| MsgType | Name | Purpose |
|---------|------|---------|
| **2** | Resend Request | Request retransmission of messages |
| **4** | Sequence Reset | Reset sequence numbers |

**Key Recovery Fields:**

| Tag | Name | Description |
|-----|------|-------------|
| **7** | BeginSeqNo | First sequence number to resend |
| **16** | EndSeqNo | Last sequence number (0 = infinity) |
| **43** | PossDupFlag | Y = This is a duplicate/resend |
| **123** | GapFillFlag | Y = This is a gap fill |
| **36** | NewSeqNo | New sequence number (for reset) |

### 7.6 Logout Process

```
  Initiator                                    Acceptor
      │                                            │
      │ ──────── LOGOUT (35=5) ──────────────────▶ │
      │          Text="End of day"                 │
      │                                            │
      │ ◀─────── LOGOUT (35=5) ───────────────────│
      │          Text="Goodbye"                    │
      │                                            │
      │ ──────── TCP DISCONNECT ─────────────────▶ │
      │                                            │
```

---

## 8. Application Layer

The application layer handles business-level messages.

### 8.1 Message Categories

```
┌─────────────────────────────────────────────────────────────────────┐
│                    APPLICATION MESSAGE CATEGORIES                    │
├─────────────────────────────────────────────────────────────────────┤
│                                                                      │
│  PRE-TRADE                                                           │
│  ├── Market Data (Quotes, Trades, Book Depth)                       │
│  ├── Security Information                                           │
│  └── Indications of Interest (IOI)                                  │
│                                                                      │
│  TRADE                                                               │
│  ├── Order Entry (New, Cancel, Replace)                             │
│  ├── Order Status                                                   │
│  └── Execution Reports (Fills, Rejects)                             │
│                                                                      │
│  POST-TRADE                                                          │
│  ├── Allocations                                                    │
│  ├── Settlement Instructions                                        │
│  └── Trade Capture Reports                                          │
│                                                                      │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.2 Order Entry Messages

#### New Order Single (35=D)

Used to submit a new order.

```
8=FIX.4.4|9=XXX|35=D|49=CLIENT|56=BROKER|34=2|52=20260206-10:00:00|
11=ORD001|        ← ClOrdID (unique order ID from client)
21=1|             ← HandlInst (1=Automated)
55=AAPL|          ← Symbol
54=1|             ← Side (1=Buy, 2=Sell)
60=20260206-10:00:00| ← TransactTime
38=1000|          ← OrderQty
40=2|             ← OrdType (2=Limit)
44=150.50|        ← Price
59=0|             ← TimeInForce (0=Day)
10=XXX|
```

#### Order Cancel Request (35=F)

Used to cancel an existing order.

```
8=FIX.4.4|9=XXX|35=F|49=CLIENT|56=BROKER|34=3|52=20260206-10:01:00|
11=CXL001|        ← ClOrdID (new unique ID for this cancel)
41=ORD001|        ← OrigClOrdID (ID of order to cancel)
55=AAPL|          ← Symbol
54=1|             ← Side
60=20260206-10:01:00| ← TransactTime
38=1000|          ← OrderQty
10=XXX|
```

#### Order Cancel/Replace Request (35=G)

Used to modify an existing order.

```
8=FIX.4.4|9=XXX|35=G|49=CLIENT|56=BROKER|34=4|52=20260206-10:02:00|
11=REP001|        ← ClOrdID (new unique ID)
41=ORD001|        ← OrigClOrdID (ID of order to modify)
55=AAPL|          ← Symbol
54=1|             ← Side
60=20260206-10:02:00| ← TransactTime
38=500|           ← OrderQty (new quantity)
40=2|             ← OrdType
44=151.00|        ← Price (new price)
10=XXX|
```

### 8.3 Execution Report (35=8)

The Execution Report is the most important response message. It confirms order status and fills.

```
8=FIX.4.4|9=XXX|35=8|49=BROKER|56=CLIENT|34=2|52=20260206-10:00:01|
37=BROKER123|     ← OrderID (broker's order ID)
17=EXEC001|       ← ExecID (unique execution ID)
150=F|            ← ExecType (F=Trade/Fill)
39=1|             ← OrdStatus (1=Partially Filled)
11=ORD001|        ← ClOrdID
55=AAPL|          ← Symbol
54=1|             ← Side
38=1000|          ← OrderQty (original)
44=150.50|        ← Price (order price)
32=500|           ← LastQty (quantity of this fill)
31=150.45|        ← LastPx (price of this fill)
151=500|          ← LeavesQty (remaining)
14=500|           ← CumQty (total filled)
6=150.45|         ← AvgPx (average fill price)
10=XXX|
```

---

## 9. Message Types Reference

### 9.1 Session-Level Messages

| MsgType (35) | Name | Direction | Description |
|--------------|------|-----------|-------------|
| **A** | Logon | Both | Establish session |
| **5** | Logout | Both | End session |
| **0** | Heartbeat | Both | Keep-alive |
| **1** | Test Request | Both | Check connection |
| **2** | Resend Request | Both | Request missed messages |
| **3** | Reject | Both | Session-level reject |
| **4** | Sequence Reset | Both | Reset sequence numbers |

### 9.2 Application-Level Messages

| MsgType (35) | Name | Direction | Description |
|--------------|------|-----------|-------------|
| **D** | New Order Single | Client→Broker | Submit new order |
| **E** | Order List | Client→Broker | Submit list of orders |
| **F** | Order Cancel Request | Client→Broker | Cancel order |
| **G** | Order Cancel/Replace | Client→Broker | Modify order |
| **H** | Order Status Request | Client→Broker | Query order status |
| **8** | Execution Report | Broker→Client | Order/execution status |
| **9** | Order Cancel Reject | Broker→Client | Cancel rejected |
| **J** | Allocation | Client→Broker | Trade allocation |
| **V** | Market Data Request | Client→Broker | Subscribe to market data |
| **W** | Market Data Snapshot | Broker→Client | Full market data |
| **X** | Market Data Incremental | Broker→Client | Market data update |
| **Y** | Market Data Request Reject | Broker→Client | Subscription rejected |

---

## 10. Order Lifecycle

### 10.1 Successful Order Flow

```
  Buy-Side (Client)                           Sell-Side (Broker)
        │                                            │
        │ ──── New Order Single (35=D) ────────────▶ │
        │      ClOrdID=ORD001                        │
        │      Symbol=AAPL, Side=Buy                 │
        │      Qty=1000, Price=150.00                │
        │                                            │
        │ ◀─── Execution Report (35=8) ───────────── │
        │      ExecType=0 (New)                      │  ORDER ACKNOWLEDGED
        │      OrdStatus=0 (New)                     │
        │                                            │
        │ ◀─── Execution Report (35=8) ───────────── │
        │      ExecType=F (Trade)                    │  PARTIAL FILL
        │      OrdStatus=1 (Partially Filled)        │  (600 shares @ 149.95)
        │      LastQty=600, LastPx=149.95            │
        │      LeavesQty=400, CumQty=600             │
        │                                            │
        │ ◀─── Execution Report (35=8) ───────────── │
        │      ExecType=F (Trade)                    │  COMPLETE FILL
        │      OrdStatus=2 (Filled)                  │  (400 shares @ 150.00)
        │      LastQty=400, LastPx=150.00            │
        │      LeavesQty=0, CumQty=1000              │
        │      AvgPx=149.97                          │
        │                                            │
```

### 10.2 Order Cancellation Flow

```
  Buy-Side (Client)                           Sell-Side (Broker)
        │                                            │
        │ ──── Order Cancel Request (35=F) ────────▶ │
        │      ClOrdID=CXL001                        │
        │      OrigClOrdID=ORD001                    │
        │                                            │
        │ ◀─── Execution Report (35=8) ───────────── │
        │      ExecType=4 (Canceled)                 │  ORDER CANCELED
        │      OrdStatus=4 (Canceled)                │
        │      OrigClOrdID=ORD001                    │
        │                                            │
```

### 10.3 Order Rejection Flow

```
  Buy-Side (Client)                           Sell-Side (Broker)
        │                                            │
        │ ──── New Order Single (35=D) ────────────▶ │
        │      ClOrdID=ORD002                        │
        │      Symbol=INVALID                        │
        │                                            │
        │ ◀─── Execution Report (35=8) ───────────── │
        │      ExecType=8 (Rejected)                 │  ORDER REJECTED
        │      OrdStatus=8 (Rejected)                │
        │      OrdRejReason=1 (Unknown Symbol)       │
        │      Text="Invalid symbol"                 │
        │                                            │
```

### 10.4 Order Status Values (Tag 39)

| Value | Status | Description |
|-------|--------|-------------|
| **0** | New | Order accepted, not yet executed |
| **1** | Partially Filled | Part of order executed |
| **2** | Filled | Fully executed |
| **3** | Done For Day | Order done for the day |
| **4** | Canceled | Order canceled |
| **5** | Replaced | Order replaced (Cancel/Replace) |
| **6** | Pending Cancel | Cancel request pending |
| **7** | Stopped | Order stopped |
| **8** | Rejected | Order rejected |
| **9** | Suspended | Order suspended |
| **A** | Pending New | New order pending |
| **B** | Calculated | Order calculated |
| **C** | Expired | Order expired |
| **D** | Accepted For Bidding | Order accepted for bidding |
| **E** | Pending Replace | Replace request pending |

### 10.5 Execution Type Values (Tag 150)

| Value | Type | Description |
|-------|------|-------------|
| **0** | New | Order acknowledged |
| **3** | Done For Day | Order done for the day |
| **4** | Canceled | Order canceled |
| **5** | Replaced | Order replaced |
| **6** | Pending Cancel | Cancel pending |
| **7** | Stopped | Order stopped |
| **8** | Rejected | Order rejected |
| **9** | Suspended | Order suspended |
| **A** | Pending New | New order pending |
| **B** | Calculated | Order calculated |
| **C** | Expired | Order expired |
| **D** | Restated | Order restated |
| **E** | Pending Replace | Replace pending |
| **F** | Trade | Execution (fill) |
| **G** | Trade Correct | Trade correction |
| **H** | Trade Cancel | Trade cancellation |

---

## 11. Field Reference

### 11.1 Order-Related Fields

| Tag | Name | Type | Description |
|-----|------|------|-------------|
| **11** | ClOrdID | String | Client's unique order ID |
| **37** | OrderID | String | Broker's order ID |
| **17** | ExecID | String | Unique execution ID |
| **41** | OrigClOrdID | String | Original order ID (for cancel/replace) |
| **55** | Symbol | String | Ticker symbol |
| **54** | Side | Char | 1=Buy, 2=Sell, 5=Sell Short |
| **38** | OrderQty | Qty | Order quantity |
| **40** | OrdType | Char | Order type |
| **44** | Price | Price | Limit price |
| **99** | StopPx | Price | Stop price |
| **59** | TimeInForce | Char | How long order is valid |
| **60** | TransactTime | UTCTimestamp | Time of transaction |

### 11.2 Order Type Values (Tag 40)

| Value | Type | Description |
|-------|------|-------------|
| **1** | Market | Execute at best available price |
| **2** | Limit | Execute at specified price or better |
| **3** | Stop | Becomes market when stop price reached |
| **4** | Stop Limit | Becomes limit when stop price reached |
| **5** | Market On Close | Execute at market close |
| **6** | With Or Without | |
| **7** | Limit Or Better | |
| **8** | Limit With Or Without | |
| **9** | On Basis | |
| **P** | Pegged | Price pegs to market |

### 11.3 Side Values (Tag 54)

| Value | Side | Description |
|-------|------|-------------|
| **1** | Buy | Buy order |
| **2** | Sell | Sell order |
| **3** | Buy Minus | Buy minus (short exempt) |
| **4** | Sell Plus | Sell plus |
| **5** | Sell Short | Short sale |
| **6** | Sell Short Exempt | Short sale exempt |

### 11.4 Time In Force Values (Tag 59)

| Value | TIF | Description |
|-------|-----|-------------|
| **0** | Day | Valid for trading day |
| **1** | GTC | Good Till Cancel |
| **2** | OPG | At the opening |
| **3** | IOC | Immediate or Cancel |
| **4** | FOK | Fill or Kill |
| **5** | GTX | Good Till Crossing |
| **6** | GTD | Good Till Date |
| **7** | ATC | At the Close |

### 11.5 Execution Fields

| Tag | Name | Type | Description |
|-----|------|------|-------------|
| **31** | LastPx | Price | Price of this fill |
| **32** | LastQty | Qty | Quantity of this fill |
| **14** | CumQty | Qty | Total filled quantity |
| **151** | LeavesQty | Qty | Remaining quantity |
| **6** | AvgPx | Price | Average fill price |
| **39** | OrdStatus | Char | Order status |
| **150** | ExecType | Char | Execution type |
| **103** | OrdRejReason | Int | Rejection reason code |

---

## 12. Checksum Calculation

### 12.1 Algorithm

The checksum (Tag 10) ensures message integrity.

```
Checksum = (Sum of ASCII values of all bytes BEFORE Tag 10) MOD 256
```

### 12.2 Step-by-Step Example

```
Message: 8=FIX.4.4|9=5|35=A|10=XXX|

Step 1: Take everything before "10=XXX|"
        "8=FIX.4.4|9=5|35=A|"
        
Step 2: Convert each character to ASCII and sum:
        '8' = 56
        '=' = 61
        'F' = 70
        'I' = 73
        'X' = 88
        '.' = 46
        '4' = 52
        '.' = 46
        '4' = 52
        '|' = 1  (SOH)
        '9' = 57
        '=' = 61
        '5' = 53
        '|' = 1  (SOH)
        '3' = 51
        '5' = 53
        '=' = 61
        'A' = 65
        '|' = 1  (SOH)
        ─────────
        Sum = 948
        
Step 3: Calculate MOD 256
        948 MOD 256 = 180
        
Step 4: Format as 3-digit string
        Checksum = "180"
        
Final: 10=180|
```

### 12.3 Important Notes

- Checksum is ALWAYS 3 characters, zero-padded (e.g., `005`, `042`, `180`)
- The SOH delimiter (ASCII 1) IS included in the calculation
- Tag 10 MUST be the last field in the message

---

## 13. Body Length Calculation

### 13.1 Algorithm

Body length (Tag 9) is the count of characters from after Tag 9's delimiter to before Tag 10.

```
Message: 8=FIX.4.4|9=XX|35=A|49=SENDER|56=TARGET|34=1|52=20260206-10:00:00|10=180|
                     ▲                                                    ▲
                     │                                                    │
                     └──────────────── Count these bytes ─────────────────┘
```

### 13.2 What's Included

```
INCLUDED in BodyLength:
├── Tag 35 (MsgType) and value
├── All other header fields AFTER Tag 9
├── All body fields
├── All SOH delimiters between fields
└── Does NOT include Tag 10 (CheckSum)

NOT INCLUDED in BodyLength:
├── Tag 8 (BeginString)
├── Tag 9 (BodyLength) itself
└── Tag 10 (CheckSum)
```

### 13.3 Example

```
Full message:
8=FIX.4.4|9=70|35=A|49=SENDER|56=TARGET|34=1|52=20260206-10:00:00|98=0|108=30|10=180|

Body to count (between Tag 9 and Tag 10):
35=A|49=SENDER|56=TARGET|34=1|52=20260206-10:00:00|98=0|108=30|

Character count:
"35=A|49=SENDER|56=TARGET|34=1|52=20260206-10:00:00|98=0|108=30|"
= 70 characters

BodyLength = 70
```

---

## 14. Timestamps in FIX

### 14.1 Format

FIX uses UTC timestamps in a specific format:

```
YYYYMMDD-HH:MM:SS              (seconds)
YYYYMMDD-HH:MM:SS.sss          (milliseconds)
YYYYMMDD-HH:MM:SS.ssssss       (microseconds)
YYYYMMDD-HH:MM:SS.sssssssss    (nanoseconds)
```

### 14.2 Examples

| Timestamp | Meaning |
|-----------|---------|
| `20260206-14:30:45` | Feb 6, 2026, 2:30:45 PM UTC |
| `20260206-14:30:45.123` | ... with 123 milliseconds |
| `20260206-14:30:45.123456` | ... with microseconds |

### 14.3 Key Timestamp Fields

| Tag | Name | Description |
|-----|------|-------------|
| **52** | SendingTime | When message was sent |
| **60** | TransactTime | When business transaction occurred |
| **122** | OrigSendingTime | Original send time (for resends) |

### 14.4 Important Notes

- Always use **UTC** (not local time)
- Millisecond precision is common in modern systems
- Consistent precision should be used throughout a session

---

## 15. FIX Versions

### 15.1 Version Comparison

| Version | Year | Key Features |
|---------|------|--------------|
| **FIX 4.0** | 1995 | First public release |
| **FIX 4.1** | 1998 | Program trading |
| **FIX 4.2** | 2000 | Most widely adopted, stable |
| **FIX 4.3** | 2001 | Multi-leg instruments |
| **FIX 4.4** | 2003 | Enhanced market data, allocations |
| **FIX 5.0** | 2006 | Separated transport/application layers |

### 15.2 FIX 5.0 Architecture

FIX 5.0 introduced **FIXT** (FIX Transport) to separate concerns:

```
┌─────────────────────────────────────────────────────────────────────┐
│  FIX 4.x (Combined)              │  FIX 5.0 (Separated)             │
├─────────────────────────────────────────────────────────────────────┤
│                                  │                                   │
│  ┌───────────────────────────┐   │  ┌───────────────────────────┐   │
│  │     FIX 4.4 Protocol      │   │  │    FIX 5.0 Application    │   │
│  │                           │   │  │    (Business Messages)    │   │
│  │  • Session messages       │   │  └───────────────────────────┘   │
│  │  • Application messages   │   │              │                   │
│  │  • Tightly coupled        │   │              ▼                   │
│  │                           │   │  ┌───────────────────────────┐   │
│  └───────────────────────────┘   │  │    FIXT 1.1 Transport     │   │
│                                  │  │    (Session Layer)        │   │
│                                  │  └───────────────────────────┘   │
│                                  │                                   │
└─────────────────────────────────────────────────────────────────────┘
```

### 15.3 Which Version to Use?

- **New projects**: FIX 4.4 (most compatible) or FIX 5.0
- **Legacy systems**: Often FIX 4.2
- **Our implementation**: FIX 4.4 (good balance of features and simplicity)

---

## 16. Glossary

| Term | Definition |
|------|------------|
| **Acceptor** | FIX engine that accepts incoming connections (server) |
| **Buy-Side** | Asset managers, hedge funds, institutional investors |
| **ClOrdID** | Client Order ID - unique identifier assigned by order originator |
| **Counterparty** | The other party in a FIX session |
| **ECN** | Electronic Communication Network |
| **ExecID** | Execution ID - unique identifier for each execution report |
| **Fill** | Execution of an order (partial or complete) |
| **Gap** | Missing sequence numbers indicating lost messages |
| **Heartbeat** | Keep-alive message sent periodically |
| **Initiator** | FIX engine that initiates connections (client) |
| **IOC** | Immediate or Cancel - order type |
| **OMS** | Order Management System |
| **OrderID** | Broker/exchange assigned order identifier |
| **Resend** | Retransmission of missed messages |
| **Sell-Side** | Broker-dealers, market makers |
| **Sequence Number** | Incrementing number on each message |
| **Session** | Logical connection between two FIX engines |
| **SOH** | Start of Header - ASCII character 1, field delimiter |
| **Tag** | Numeric field identifier |

---

## References

- [FIX Trading Community](https://www.fixtrading.org/)
- [FIX 4.4 Specification](https://www.fixtrading.org/standards/fix-4-4/)
- [FIX Protocol Wikipedia](https://en.wikipedia.org/wiki/Financial_Information_eXchange)

---

> **Document Version**: 1.0  
> **Last Updated**: February 2026  
> **Author**: FIX Protocol Learning Project
