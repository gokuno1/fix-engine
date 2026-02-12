package com.fixprotocol.session;

import lombok.Builder;
import lombok.Value;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Mutable session state for a FIX session (SenderCompID + TargetCompID).
 * Holds sequence numbers and heartbeat interval. Sequence counters are
 * thread-safe via atomics; persistence is delegated to {@link com.fixprotocol.session.store.SessionStore}.
 */
@Value
@Builder(toBuilder = true)
public class SessionState {

    /** Next sequence number to assign to outbound messages. */
    AtomicInteger nextOutgoingSeqNum;
    /** Next sequence number we expect to receive from the peer. */
    AtomicInteger nextExpectedIncomingSeqNum;
    /** Heartbeat interval in seconds (from Logon HeartBtInt). */
    int heartBeatIntSec;

    /**
     * Creates state with initial sequence numbers and heartbeat interval.
     *
     * @param nextOutgoing   initial outbound sequence number
     * @param nextExpected   initial expected inbound sequence number
     * @param heartBeatIntSec heartbeat interval in seconds (e.g. from Logon)
     */
    public static SessionState of(int nextOutgoing, int nextExpected, int heartBeatIntSec) {
        return SessionState.builder()
            .nextOutgoingSeqNum(new AtomicInteger(nextOutgoing))
            .nextExpectedIncomingSeqNum(new AtomicInteger(nextExpected))
            .heartBeatIntSec(Math.max(1, heartBeatIntSec))
            .build();
    }

    public int getNextOutgoingSeqNum() {
        return nextOutgoingSeqNum.get();
    }

    public int getAndIncrementOutgoing() {
        return nextOutgoingSeqNum.getAndIncrement();
    }

    public int getNextExpectedIncomingSeqNum() {
        return nextExpectedIncomingSeqNum.get();
    }

    public void setNextExpectedIncomingSeqNum(int value) {
        nextExpectedIncomingSeqNum.set(value);
    }

    public int incrementExpectedIncoming() {
        return nextExpectedIncomingSeqNum.incrementAndGet();
    }
}
