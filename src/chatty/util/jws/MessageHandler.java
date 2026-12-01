
package chatty.util.jws;

/**
 *
 * @author tduva
 */
public interface MessageHandler {

    public void handleReceived(String text);

    public void handleSent(String text);

    public void handleConnect(JWSClient c);

    public void handleDisconnect(int code);

    /**
     * Same as {@link #handleDisconnect(int)}, but also with the reason (may be
     * null). By default calls {@link #handleDisconnect(int)}.
     *
     * @param code The close code
     * @param reason The close reason, may be null
     */
    public default void handleDisconnect(int code, String reason) {
        handleDisconnect(code);
    }
}
