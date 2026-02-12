## FIX Acceptor and FIX Initiator running in Same app and using same session store is fine in production
### Using one SessionStore in that single application does not cause the test bug in normal production, because of how SessionID is used.
#### When you are the acceptor
The other party sends the first Logon.
From the message you get SessionID = (SenderCompID, TargetCompID) = (them, us).
That session is new to your store; the counterparty runs in another process and doesn’t write to your store. So you call getOrCreate(sessionId, 2, 1, ...), no existing state is found, you create it with expected seq 1, and the first Logon (seq 1) is accepted. No bug.
#### When you are the initiator
You call createSessionAsInitiator(sessionId, ...) with SessionID = (us, them) and send the first Logon.
You store state for (us, them). The exchange/broker has its own store in its own process; they don’t see your state. So again, no conflict.

So:
```
Acceptor sessions in your store look like: (Counterparty, Us) – created when you receive their first Logon.
Initiator sessions in your store look like: (Us, Counterparty) – created when you call createSessionAsInitiator and send the first Logon.
Those are different SessionIDs. You never have “our initiator created state for session X” and “our acceptor then reuses that same session X” in production, because each connection is either “they connect to us” (acceptor, key (Them, Us)) or “we connect to them” (initiator, key (Us, Them)). Client and server are different processes and different stores.
```
So:
``` 
running both acceptor and initiator in the same application, and even using the same session store, does not cause the bug in production; client and server are different, and the store keys (SessionIDs) don’t overlap between the two roles.
```