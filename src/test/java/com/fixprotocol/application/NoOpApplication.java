package com.fixprotocol.application;

import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.session.SessionID;

/**
 * Application that does not send any response to admin messages.
 * Useful for the initiator side in tests where only the server responds to Logon.
 */
public final class NoOpApplication implements FIXApplication {

    @Override
    public FIXMessage fromAdmin(FIXMessage message, SessionID sessionId) {
        return null;
    }
}
