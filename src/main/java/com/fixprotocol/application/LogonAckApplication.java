package com.fixprotocol.application;

import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.session.SessionID;

import java.time.LocalDateTime;

/**
 * Minimal application that responds to Logon with a Logon ack
 * (same MsgType 35=A, reversed Sender/Target, seq 2, current time).
 */
public final class LogonAckApplication implements FIXApplication {

    @Override
    public FIXMessage fromAdmin(FIXMessage message, SessionID sessionId) {
        if (message == null || !MsgType.LOGON.equals(message.getMsgType())) {
            return null;
        }
        FIXMessage ack = message.copy().reverseRoute();
        ack.setMsgSeqNum(2);
        ack.setSendingTime(LocalDateTime.now());
        return ack;
    }
}
