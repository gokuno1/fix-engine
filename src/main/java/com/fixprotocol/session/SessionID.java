package com.fixprotocol.session;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.core.FIXMessage;
import lombok.Value;

/**
 * Identifies a FIX session (sender and target comp IDs).
 * Used by the application layer and session management.
 */
@Value
public class SessionID {

    String senderCompID;
    String targetCompID;

    /**
     * Creates a SessionID from the first received message (e.g. Logon).
     */
    public static SessionID fromMessage(FIXMessage message) {
        String sender = message.getField(FixTags.SENDER_COMP_ID);
        String target = message.getField(FixTags.TARGET_COMP_ID);
        return new SessionID(sender != null ? sender : "", target != null ? target : "");
    }

    /**
     * Returns a canonical key for store lookups so that (A,B) and (B,A) map to the same session.
     */
    public String getCanonicalKey() {
        int c = senderCompID.compareTo(targetCompID);
        return c <= 0 ? senderCompID + "-" + targetCompID : targetCompID + "-" + senderCompID;
    }

    @Override
    public String toString() {
        return senderCompID + "-" + targetCompID;
    }
}
