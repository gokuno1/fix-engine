# FIX Protocol Test Cases Reference

This document lists every test case in the project and explains what functionality it tests. Use it to understand the **FIX Message** model, **parsing logic**, **builder logic**, and how they map to FIX protocol behavior.

---

## 1. FIXMessage Tests (`FIXMessageTest.java`)

**Purpose:** Tests the in-memory FIX message model (tag-value storage, convenience getters/setters, and utilities).

### 1.1 Field Setting Tests

| Test | What It Tests |
|------|----------------|
| **shouldSetAndGetStringField** | Setting and retrieving a string field (e.g. Symbol 55). Confirms tag-value storage works for strings. |
| **shouldSetAndGetIntegerField** | Setting and getting integer fields (e.g. OrderQty 38). Verifies `getFieldAsInt()` parses stored string to int. |
| **shouldSetAndGetDoubleField** | Setting and getting decimal fields (e.g. Price 44). Verifies `getFieldAsDouble()` parsing. |
| **shouldSetAndGetBooleanFieldTrue** | Boolean true → stored as "Y", retrieved correctly. |
| **shouldSetAndGetBooleanFieldFalse** | Boolean false → stored as "N", retrieved correctly. |
| **shouldSetAndGetCharField** | Single-char fields (e.g. Side 54) set and retrieved via `getFieldAsChar()`. |
| **shouldSetAndGetDateTimeField** | LocalDateTime stored in FIX format (e.g. `20260207-10:30:45.123`) and round-trip. |
| **shouldSupportMethodChaining** | `setField()` returns `this` so calls can be chained; field count is correct. |
| **shouldNotSetNullStringValue** | Passing null for a string value does not add the field (avoids sending empty/null in wire format). |

### 1.2 Field Getting Tests

| Test | What It Tests |
|------|----------------|
| **shouldReturnNullForMissingField** | `getField(tag)` returns null when tag is not present. |
| **shouldReturnDefaultValueForMissingField** | `getField(tag, default)` returns default when field is missing. |
| **shouldReturnDefaultIntForMissingField** | `getFieldAsInt(tag, default)` for missing numeric field. |
| **shouldReturnDefaultDoubleForMissingField** | `getFieldAsDouble(tag, default)` for missing decimal field. |
| **shouldThrowForMissingRequiredIntField** | `getFieldAsInt(tag)` without default throws when field is missing. |
| **shouldThrowForMissingRequiredDoubleField** | `getFieldAsDouble(tag)` without default throws when field is missing. |

### 1.3 Convenience Method Tests

| Test | What It Tests |
|------|----------------|
| **shouldGetAndSetBeginString** | Header field 8 (BeginString) via dedicated getter/setter. |
| **shouldGetAndSetMsgType** | Tag 35 (MsgType) via `setMsgType`/`getMsgType` (e.g. "D" for New Order Single). |
| **shouldGetAndSetSenderCompID** | Tag 49 (SenderCompID) – who sent the message. |
| **shouldGetAndSetTargetCompID** | Tag 56 (TargetCompID) – intended recipient. |
| **shouldGetAndSetMsgSeqNum** | Tag 34 (MsgSeqNum) – sequence number for ordering and gap detection. |
| **shouldIdentifySessionMessage** | `isSessionMessage()` true for session-level types (e.g. Logon A, Heartbeat 0, Logout 5). |
| **shouldIdentifyApplicationMessage** | `isApplicationMessage()` true for app-level types (e.g. New Order Single D, Execution Report 8). |

### 1.4 Utility Method Tests

| Test | What It Tests |
|------|----------------|
| **shouldCheckFieldExists** | `hasField(tag)` returns true/false correctly. |
| **shouldRemoveField** | `removeField(tag)` removes tag and returns previous value. |
| **shouldClearAllFields** | `clear()` removes all tag-value pairs. |
| **shouldGetAllFields** | `getAllFields()` returns a map of all tag→value. |
| **shouldCopyMessage** | `copy()` creates an independent copy; changes to original don’t affect copy. |
| **shouldReverseRoute** | `reverseRoute()` swaps SenderCompID↔TargetCompID and SenderSubID↔TargetSubID (for building responses). |

### 1.5 ToString Tests

| Test | What It Tests |
|------|----------------|
| **shouldProvideReadableToString** | `toString()` includes human-readable MsgType and CompIDs. |
| **shouldProvideDetailedToString** | `toDetailedString()` includes tag numbers and names (e.g. "55 (Symbol) = AAPL"). |

### 1.6 Equality Tests

| Test | What It Tests |
|------|----------------|
| **shouldBeEqualWhenSameFields** | Two messages with same tag-value set are equal; hashCodes match. |
| **shouldNotBeEqualWhenDifferentFields** | Different field values → not equal. |

---

## 2. FIXParser Tests (`FIXParserTest.java`)

**Purpose:** Tests conversion from **raw FIX wire format** (string or byte array) into a `FIXMessage` object, including validation and error handling.

### 2.1 Basic Parsing Tests

| Test | What It Tests |
|------|----------------|
| **shouldParseValidLogonMessage** | Full parse of a Logon (35=A): BeginString, MsgType, CompIDs, MsgSeqNum, SendingTime, EncryptMethod (98), HeartBtInt (108). Validates required header/body fields. |
| **shouldParseNewOrderSingle** | Parse of New Order Single (35=D): ClOrdID (11), HandlInst (21), Symbol (55), Side (54), TransactTime (60), OrderQty (38), OrdType (40), Price (44), TimeInForce (59). |
| **shouldParseExecutionReport** | Parse of Execution Report (35=8): OrderID (37), ExecID (17), ExecType (150), OrdStatus (39), LastQty (32), LastPx (31), CumQty (14), AvgPx (6), LeavesQty (151). |
| **shouldParseWithSOHDelimiter** | Same parsing logic works when field delimiter is SOH (`\u0001`) instead of pipe. |
| **shouldParseFromByteArray** | Overload `parse(byte[])` produces same result as `parse(String)` for same content. |

### 2.2 Validation Tests

| Test | What It Tests |
|------|----------------|
| **shouldRejectInvalidChecksum** | If tag 10 (CheckSum) does not match calculated checksum, parser throws FIXParseException (with validation enabled). |
| **shouldRejectWithoutBeginString** | Message without tag 8 (BeginString) is rejected. |
| **shouldRejectWithoutMsgType** | Message without tag 35 (MsgType) is rejected. |
| **shouldRejectWithoutCheckSum** | Message without tag 10 (CheckSum) is rejected. |
| **shouldRejectWrongFieldOrderBeginString** | FIX requires BeginString first; wrong order causes parse failure. |
| **shouldParseWithoutValidation** | With validation disabled, parser still builds FIXMessage even when checksum is wrong (for debugging/tolerance). |

### 2.3 Error Handling Tests

| Test | What It Tests |
|------|----------------|
| **shouldThrowForNullInput** | `parse((String) null)` throws FIXParseException. |
| **shouldThrowForEmptyInput** | `parse("")` throws FIXParseException. |
| **shouldThrowForMalformedField** | A segment like `35A` (missing `=`) throws with message about missing '='. |
| **shouldThrowForInvalidTagNumber** | Non-numeric tag (e.g. `abc=A`) throws for invalid tag. |
| **shouldThrowForTooFewFields** | Body length claims more content than present (e.g. 9=5 but almost no body) → "too few fields" error. |

### 2.4 Extract Field Tests

| Test | What It Tests |
|------|----------------|
| **shouldExtractField** | `extractField(rawMessage, tag)` returns value of that tag without full parse (e.g. MsgType, SenderCompID). |
| **shouldReturnNullForMissingField** | `extractField` returns null if tag is not in message. |
| **shouldExtractFirstField** | Correctly extracts first field (BeginString) when multiple fields exist. |

### 2.5 Message Type Check Tests

| Test | What It Tests |
|------|----------------|
| **shouldIdentifyMessageType** | `isMessageType(rawMessage, MsgType.LOGON)` is true when 35=A; false for e.g. Logout. |

### 2.6 Edge Case Tests

| Test | What It Tests |
|------|----------------|
| **shouldHandleValueWithEquals** | Field value can contain `=` (e.g. Text 58 = "Error=InvalidOrder"); only first `=` is tag-value separator. |
| **shouldHandleEmptyFieldValue** | Tag present with empty value (e.g. `58=`) is stored and returned as empty string. |
| **shouldHandleLargeSeqNum** | MsgSeqNum can be large (e.g. 999999999) without overflow/parse error. |

---

## 3. FIXBuilder Tests (`FIXBuilderTest.java`)

**Purpose:** Tests conversion from **FIXMessage** object to **raw FIX wire format** (and optional readable format), including field order, body length, and checksum.

### 3.1 Basic Building Tests

| Test | What It Tests |
|------|----------------|
| **shouldBuildValidLogonMessage** | Building a Logon: output starts with `8=FIX.4.4|9=`, contains 35=A, 49, 56, 34, 98, 108, and ends with `10=XXX|`; checksum verifies. |
| **shouldBuildValidNewOrderSingle** | Building New Order Single: contains 35=D, 11, 55, 54, 38, 40, 44; checksum valid. |
| **shouldBuildWithSOHDelimiter** | `build(message, '\u0001')` uses SOH; no pipe in output; checksum still valid. |
| **shouldUseDefaultSOHDelimiter** | `build(message)` with no delimiter uses SOH by default (FIX standard). |

### 3.2 Round Trip Tests

| Test | What It Tests |
|------|----------------|
| **shouldRoundTripLogon** | Build Logon → parse → compare MsgType, CompIDs, MsgSeqNum, EncryptMethod, HeartBtInt. |
| **shouldRoundTripNewOrderSingle** | Build New Order Single → parse → ClOrdID, Symbol, OrderQty, Price match. |
| **shouldRoundTripExecutionReport** | Build Execution Report → parse → ExecType, OrdStatus, LastQty, LastPx match. |

### 3.3 Field Order Tests

| Test | What It Tests |
|------|----------------|
| **shouldPlaceBeginStringFirst** | Output starts with `8=FIX.4.4|`. |
| **shouldPlaceBodyLengthSecond** | After BeginString comes `9=<length>|`. |
| **shouldPlaceMsgTypeThird** | After body length comes `35=<type>|`. |
| **shouldPlaceCheckSumLast** | Message ends with `10=XXX|` (3-digit checksum). |

### 3.4 Validation Tests (Builder)

| Test | What It Tests |
|------|----------------|
| **shouldThrowForNullMessage** | `build(null)` throws IllegalArgumentException. |
| **shouldThrowForMissingMsgType** | Message without MsgType cannot be built. |
| **shouldThrowForMissingSenderCompID** | Missing SenderCompID (49) causes exception. |
| **shouldThrowForMissingTargetCompID** | Missing TargetCompID (56) causes exception. |
| **shouldThrowForMissingMsgSeqNum** | Missing MsgSeqNum (34) causes exception. |
| **shouldThrowForMissingSendingTime** | Missing SendingTime (52) causes exception. |

### 3.5 Body Length Tests

| Test | What It Tests |
|------|----------------|
| **shouldCalculateCorrectBodyLength** | The value in tag 9 (BodyLength) equals the number of characters between BodyLength and CheckSum (exclusive), as per FIX. |

### 3.6 Readable Format Tests

| Test | What It Tests |
|------|----------------|
| **shouldBuildReadableFormat** | `buildReadable(message)` produces string with tag names (e.g. "35(MsgType)=D", "55(Symbol)=AAPL"). |
| **shouldReturnNullForNullMessage** | `buildReadable(null)` returns the string `"null"`. |

### 3.7 Default Version Tests

| Test | What It Tests |
|------|----------------|
| **shouldUseDefaultVersion** | If message has no BeginString, builder uses constructor default (e.g. FIX.4.4). |
| **shouldUseMessageVersion** | If message has BeginString set (e.g. FIX.4.2), that is used in output. |
| **shouldAllowCustomDefaultVersion** | `new FIXBuilder("FIX.4.2")` makes FIX.4.2 the default when message doesn’t set BeginString. |

---

## 4. ChecksumCalculator Tests (`ChecksumCalculatorTest.java`)

**Purpose:** Tests FIX checksum (tag 10): calculation, verification, extraction, append, and format validation.

### 4.1 Calculate Tests

| Test | What It Tests |
|------|----------------|
| **shouldCalculateChecksumForSimpleMessage** | Checksum is 3 digits, numeric (sum of bytes mod 256, zero-padded). |
| **shouldFormatWithLeadingZeros** | Small sum (e.g. 97) is formatted as "097". |
| **shouldHandleSOHDelimiter** | Calculation works when delimiter is SOH. |
| **shouldThrowForNullInput** | `calculate((String) null)` throws IllegalArgumentException. |
| **shouldThrowForEmptyInput** | `calculate("")` throws. |
| **shouldCalculateFromByteArray** | `calculate(byte[])` overload produces 3-digit checksum. |

### 4.2 Verify Tests

| Test | What It Tests |
|------|----------------|
| **shouldVerifyValidChecksumPipe** | When tag 10 value matches calculated checksum (pipe delimiter), `verify` returns true. |
| **shouldVerifyValidChecksumSOH** | Same for SOH-delimited message. |
| **shouldDetectInvalidChecksum** | Wrong tag 10 value → `verify` returns false. |
| **shouldThrowForMissingChecksumField** | Message without tag 10 throws FIXParseException (e.g. "Tag 10"). |
| **shouldReturnFalseForNullInput** | `verify(null)` returns false. |
| **shouldReturnFalseForEmptyInput** | `verify("")` returns false. |

### 4.3 Extract Checksum Tests

| Test | What It Tests |
|------|----------------|
| **shouldExtractChecksum** | `extractChecksum(message)` returns the value of tag 10 (e.g. "123"). |
| **shouldExtractChecksumSOH** | Same with SOH-delimited message. |
| **shouldReturnNullWhenNotFound** | No tag 10 → null. |
| **shouldReturnNullForNullInput** | null input → null. |

### 4.4 Append Checksum Tests

| Test | What It Tests |
|------|----------------|
| **shouldAppendChecksumPipe** | `appendChecksum(content, '|')` appends `10=<checksum>|`; `verify(result)` is true. |
| **shouldAppendChecksumSOH** | Same with SOH; verification passes. |
| **shouldAddTrailingDelimiterIfMissing** | If content has no trailing delimiter, append still produces verifiable message. |
| **shouldUseDefaultSOHDelimiter** | `appendChecksum(content)` uses SOH when no delimiter given. |

### 4.5 Format Validation Tests

| Test | What It Tests |
|------|----------------|
| **shouldValidateChecksumFormat** | `isValidFormat(checksum)`: true for 3-digit strings (000, 001, 123, 255, 999); false for 2 digits, 4 digits, non-numeric, empty. |
| **shouldReturnFalseForNullFormat** | `isValidFormat(null)` is false. |

### 4.6 Known Checksum Tests

| Test | What It Tests |
|------|----------------|
| **shouldCalculateKnownChecksum** | For a real-style Logon body, calculate checksum, append, then verify and extract; round-trip consistency. |

---

## 5. How This Maps to FIX “Business” Logic

- **FIX Message (FIXMessageTest):** Covers the **data model**: what a FIX message is in memory (tag-value map, required header fields, types, session vs application). No wire format or transport.
- **Parsing (FIXParserTest):** Covers **wire → object**: delimiter handling (SOH/pipe), required header (8, 9, 35, 10), field order (8 first), checksum validation, and handling of malformed input. This is the “ingestion” side of the protocol.
- **Building (FIXBuilderTest):** Covers **object → wire**: correct field order (8, 9, 35… 10 last), body length calculation, checksum append, and required-field checks before sending. This is the “serialization” side.
- **Checksum (ChecksumCalculatorTest):** Covers the **integrity rule** of FIX: tag 10 = sum of all bytes (before tag 10) mod 256, 3 digits. Used by both parser (validate) and builder (append).

For **comparison with actual FIX business logic**, you would additionally consider (often outside these tests):

- **Session lifecycle:** Logon (A) → Heartbeats (0) / TestRequest (1) / Logout (5); sequence number and gap fill (4, 5).
- **Application flow:** New Order Single (D) → Execution Report (8) with ExecType (150) and OrdStatus (39); reject/cancel/replace handling.
- **Required vs optional fields per message type** (e.g. which tags are mandatory for 35=D vs 35=8).
- **Enums and code sets:** Side (54), OrdType (40), TimeInForce (59), OrdStatus (39), ExecType (150), etc.

The tests above give you a solid reference for **what the codebase guarantees** about message representation, parsing, and building; you can then compare that to FIX specifications (e.g. FIX 4.4) and your own business rules for session and application messages.
