package com.fixprotocol.application;

import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.session.SessionID;

/**
 * Application callbacks for session-level (admin) and application-level messages.
 * Return value from fromAdmin is the response message to send, or null.
 */
public interface FIXApplication {

    /**
     * Called when a session-level (admin) message is received.
     *
     * @param message   the received FIX message
     * @param sessionId the session identifier (e.g. from the message)
     * @return the response message to send (e.g. Logon ack), or null if no response
     */
    FIXMessage fromAdmin(FIXMessage message, SessionID sessionId);
}
