
package chatty.util.api.hermes;

import chatty.util.Debugging;
import chatty.util.JSONUtil;
import chatty.util.StringUtil;
import chatty.util.api.TwitchApi;
import chatty.util.jws.JWSClient;
import java.net.URI;
import java.time.Instant;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

/**
 * Receives Channel Points redemptions of any channel through Hermes, the
 * undocumented WebSocket the Twitch website uses (which replaced PubSub). The
 * channel topic is public, so no login is used.
 *
 * Since this isn't an official API it may stop working at any time. If it
 * looks like it doesn't work anymore (connection or subscriptions rejected,
 * unexpected data) the listener is informed and this stops itself, instead of
 * retrying forever.
 *
 * @author tduva
 */
public class HermesManager {

    private static final Logger LOGGER = Logger.getLogger(HermesManager.class.getName());

    /**
     * The Client-ID of the Twitch website, which Hermes expects.
     */
    private static final String CLIENT_ID = "kimne78kx3ncx6brgo4mv6wki5h1ko";
    private static final String URL = "wss://hermes.twitch.tv/v1?clientId="+CLIENT_ID;
    private static final String TOPIC_PREFIX = "community-points-channel-v1.";

    /**
     * Connections that ended before a session was started (while chat was
     * connected, so it's likely not a general connection issue), in a row.
     */
    private static final int MAX_FAILED_CONNECTIONS = 8;

    /**
     * Rejected subscriptions (without any accepted ones in the session).
     */
    private static final int MAX_FAILED_SUBSCRIPTIONS = 3;

    /**
     * Messages that couldn't be parsed, in a row.
     */
    private static final int MAX_PARSE_ERRORS = 5;

    private static final int WELCOME_TIMEOUT_SECONDS = 30;

    public interface Listener {

        /**
         * A redemption was received. Called from the connection thread.
         *
         * @param stream The stream (lowercase login) of the channel
         * @param redemption The redemption
         */
        void redemption(String stream, HermesRedemption redemption);

        /**
         * Hermes doesn't seem to work anymore, so it has been stopped.
         *
         * @param reason Technical description of the problem
         */
        void failed(String reason);
    }

    private final TwitchApi api;
    private final Listener listener;
    private final BooleanSupplier isOnline;
    private final String server;

    /**
     * Streams that should be subscribed to (channels that are open).
     */
    private final Set<String> streams = new HashSet<>();

    /**
     * Stream to channel id, for streams the id was received for.
     */
    private final Map<String, String> ids = new HashMap<>();

    /**
     * Subscription id to stream, for the current session.
     */
    private final Map<String, String> subscriptions = new HashMap<>();
    
    /**
     * Recently received events (redemption id, type and status), to ignore
     * duplicates (e.g. after a reconnect).
     */
    private final Set<String> recentEvents = Collections.newSetFromMap(new LinkedHashMap<String, Boolean>() {
        
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > 500;
        }
    });

    private boolean enabled;
    private HermesConnection connection;
    private Timer timer;
    private boolean sessionStarted;
    private int keepaliveSeconds;
    private int failedConnections;
    private int failedSubscriptions;
    private int okSubscriptions;
    private int parseErrors;

    /**
     * 
     * @param api Used to get the channel ids
     * @param listener Receives redemptions and failure
     * @param isOnline Whether chat is connected, so a failed Hermes connection
     * is likely not due to a general connection issue
     */
    public HermesManager(TwitchApi api, Listener listener, BooleanSupplier isOnline) {
        this(api, listener, isOnline, URL);
    }
    
    /**
     * With a custom server, for testing.
     * 
     * @param api
     * @param listener
     * @param isOnline
     * @param server 
     */
    public HermesManager(TwitchApi api, Listener listener, BooleanSupplier isOnline, String server) {
        this.api = api;
        this.listener = listener;
        this.isOnline = isOnline;
        this.server = server;
    }

    //==========================
    // Public
    //==========================

    public synchronized void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        LOGGER.info("[Hermes] "+(enabled ? "Enabled" : "Disabled"));
        if (enabled) {
            failedConnections = 0;
            parseErrors = 0;
            for (String stream : streams) {
                requestId(stream);
            }
            update();
        }
        else {
            stopConnection();
        }
    }

    public synchronized boolean isEnabled() {
        return enabled;
    }

    /**
     * Receive redemptions of this stream (once enabled).
     *
     * @param stream
     */
    public synchronized void join(String stream) {
        stream = StringUtil.toLowerCase(stream);
        if (StringUtil.isNullOrEmpty(stream) || !streams.add(stream)) {
            return;
        }
        if (enabled) {
            requestId(stream);
            update();
        }
    }

    /**
     * Stop receiving redemptions of this stream.
     *
     * @param stream
     */
    public synchronized void part(String stream) {
        stream = StringUtil.toLowerCase(stream);
        if (!streams.remove(stream)) {
            return;
        }
        String subId = getSubscriptionId(stream);
        if (subId != null) {
            subscriptions.remove(subId);
            if (connection != null && sessionStarted) {
                send("unsubscribe", "{\"id\":\""+subId+"\"}");
            }
        }
        update();
    }

    /**
     * Disconnect for good (e.g. when closing the program).
     */
    public synchronized void disconnect() {
        enabled = false;
        stopConnection();
    }

    public synchronized String getStatus() {
        if (!enabled) {
            return "Hermes: Disabled";
        }
        if (connection == null) {
            return "Hermes: Not connected (no channels)";
        }
        return String.format("Hermes: %s Session: %s Subscriptions: %d/%d (ok %d, failed %d)",
                connection.getStatus(), sessionStarted, subscriptions.size(),
                streams.size(), okSubscriptions, failedSubscriptions);
    }

    //==========================
    // Internal
    //==========================

    private void requestId(String stream) {
        if (ids.containsKey(stream)) {
            return;
        }
        api.waitForUserId(r -> {
            idReceived(stream, r.getId(stream));
        }, stream);
    }

    private synchronized void idReceived(String stream, String id) {
        if (id == null) {
            LOGGER.warning("[Hermes] No id for "+stream);
            return;
        }
        ids.put(stream, id);
        if (enabled && streams.contains(stream)) {
            if (sessionStarted) {
                subscribe(stream);
            }
            update();
        }
    }

    /**
     * Connect if there is anything to subscribe to, disconnect otherwise (the
     * server closes connections without subscriptions anyway).
     */
    private void update() {
        if (!enabled) {
            return;
        }
        boolean needed = false;
        for (String stream : streams) {
            if (ids.containsKey(stream)) {
                needed = true;
            }
        }
        if (needed && connection == null) {
            startConnection();
        }
        else if (!needed && connection != null) {
            stopConnection();
        }
    }

    private void startConnection() {
        LOGGER.info("[Hermes] Connecting");
        sessionStarted = false;
        subscriptions.clear();
        connection = new HermesConnection(URI.create(server));
        connection.setDebugPrefix("[Hermes] ");
        connection.init();
        timer = new Timer("Hermes", true);
        timer.schedule(new TimerTask() {

            @Override
            public void run() {
                checkTimeout();
            }
        }, 10*1000, 10*1000);
    }

    private void stopConnection() {
        if (connection != null) {
            LOGGER.info("[Hermes] Stopping connection");
            connection.disconnect();
            connection = null;
        }
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        sessionStarted = false;
        subscriptions.clear();
    }

    private synchronized void checkTimeout() {
        if (connection == null || !connection.isOpen()) {
            return;
        }
        if (sessionStarted) {
            int timeout = Math.max(keepaliveSeconds, 15) * 3;
            if (connection.getLastReceivedSecondsAgo() > timeout) {
                LOGGER.warning("[Hermes] No message received for "+timeout+"s, reconnecting");
                connection.forceReconnect();
            }
        }
        else if (connection.getConnectionSeconds() > WELCOME_TIMEOUT_SECONDS) {
            LOGGER.warning("[Hermes] No welcome received, reconnecting");
            connection.forceReconnect();
        }
    }

    private void subscribe(String stream) {
        String id = ids.get(stream);
        if (id == null || getSubscriptionId(stream) != null) {
            return;
        }
        String subId = UUID.randomUUID().toString();
        subscriptions.put(subId, stream);
        send("subscribe", String.format("{\"id\":\"%s\",\"type\":\"pubsub\",\"pubsub\":{\"topic\":\"%s%s\"}}",
                subId, TOPIC_PREFIX, id));
    }

    private String getSubscriptionId(String stream) {
        for (Map.Entry<String, String> entry : subscriptions.entrySet()) {
            if (entry.getValue().equals(stream)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private void send(String type, String payload) {
        if (connection != null) {
            connection.sendMessage(String.format("{\"id\":\"%s\",\"type\":\"%s\",\"timestamp\":\"%s\",\"%s\":%s}",
                    UUID.randomUUID(), type, Instant.now(), type, payload));
        }
    }

    /**
     * Stop and inform the listener (in another thread, since this may be
     * called from the connection thread, which is stopped).
     *
     * @param reason
     */
    private void fail(String reason) {
        if (!enabled) {
            return;
        }
        LOGGER.warning("[Hermes] Stopping, doesn't seem to work anymore: "+reason);
        enabled = false;
        stopConnection();
        new Thread(() -> listener.failed(reason), "HermesFailed").start();
    }

    //==========================
    // Received
    //==========================

    private synchronized void connected(HermesConnection c) {
        if (c != connection) {
            return;
        }
        LOGGER.info("[Hermes] Connection opened, waiting for welcome");
        sessionStarted = false;
        subscriptions.clear();
    }

    /**
     *
     * @param c The connection
     * @param code The close code
     * @param reason The close reason (may be null)
     * @param online Whether chat is connected, so a failed connection is
     * likely not due to a general connection issue
     */
    private synchronized void disconnected(HermesConnection c, int code, String reason, boolean online) {
        if (c != connection) {
            return;
        }
        LOGGER.info("[Hermes] Disconnected ("+code+"/"+reason+")");
        if (sessionStarted) {
            // Was working, so just reconnect (done automatically)
            sessionStarted = false;
            subscriptions.clear();
            return;
        }
        if (code == 4003 || code == 4004) {
            // "Connection unused", shouldn't happen since only connected with subscriptions
            return;
        }
        if (online) {
            failedConnections++;
            LOGGER.warning("[Hermes] Connection failed ("+failedConnections+"/"+MAX_FAILED_CONNECTIONS+")");
            if (failedConnections >= MAX_FAILED_CONNECTIONS) {
                fail(String.format("Connecting failed %d times in a row (last: %s %s)",
                        failedConnections, code, reason));
            }
        }
    }

    /**
     * Handle a received message. Redemptions are added to the given list, so
     * that they can be passed to the listener without holding the lock.
     *
     * @param c The connection the message was received on
     * @param text The message
     * @param result Redemptions are added to this, together with the stream
     */
    private synchronized void received(HermesConnection c, String text,
                                       List<Map.Entry<String, HermesRedemption>> result) {
        if (c != connection) {
            return;
        }
        if (Debugging.isEnabled("hermes")) {
            Debugging.println("[Hermes] << "+text);
        }
        JSONObject message;
        try {
            message = (JSONObject) new JSONParser().parse(text);
        }
        catch (Exception ex) {
            parseError("Invalid message: "+StringUtil.shortenTo(text, 100));
            return;
        }
        String type = JSONUtil.getString(message, "type");
        if (type == null) {
            parseError("Message without type: "+StringUtil.shortenTo(text, 100));
            return;
        }
        switch (type) {
            case "welcome":
                welcome((JSONObject) message.get("welcome"));
                break;
            case "keepalive":
                break;
            case "subscribeResponse":
                subscribeResponse((JSONObject) message.get("subscribeResponse"));
                break;
            case "unsubscribeResponse":
                break;
            case "reconnect":
                LOGGER.info("[Hermes] Reconnect requested by server");
                connection.reconnect();
                break;
            case "notification":
                notification((JSONObject) message.get("notification"), result);
                break;
            default:
                LOGGER.info("[Hermes] Unknown message type: "+StringUtil.shortenTo(text, 200));
        }
    }

    private void welcome(JSONObject welcome) {
        if (welcome == null || JSONUtil.getString(welcome, "sessionId") == null) {
            parseError("Invalid welcome");
            return;
        }
        LOGGER.info("[Hermes] Session started");
        sessionStarted = true;
        failedConnections = 0;
        failedSubscriptions = 0;
        okSubscriptions = 0;
        keepaliveSeconds = JSONUtil.getInteger(welcome, "keepaliveSec", 15);
        subscriptions.clear();
        for (String stream : streams) {
            subscribe(stream);
        }
    }

    private void subscribeResponse(JSONObject response) {
        if (response == null) {
            parseError("Invalid subscribe response");
            return;
        }
        String result = JSONUtil.getString(response, "result");
        JSONObject subscription = (JSONObject) response.get("subscription");
        String subId = subscription != null ? JSONUtil.getString(subscription, "id") : null;
        String stream = subscriptions.get(subId);
        if ("ok".equals(result)) {
            okSubscriptions++;
            return;
        }
        failedSubscriptions++;
        LOGGER.warning("[Hermes] Subscribing to "+stream+" failed: "+result);
        if (subId != null) {
            subscriptions.remove(subId);
        }
        if (failedSubscriptions >= MAX_FAILED_SUBSCRIPTIONS && okSubscriptions == 0) {
            fail(String.format("Subscribing failed %d times (last: %s)", failedSubscriptions, result));
        }
    }

    private void notification(JSONObject notification,
                              List<Map.Entry<String, HermesRedemption>> result) {
        if (notification == null) {
            parseError("Invalid notification");
            return;
        }
        if (!"pubsub".equals(JSONUtil.getString(notification, "type"))) {
            return;
        }
        JSONObject subscription = (JSONObject) notification.get("subscription");
        String subId = subscription != null ? JSONUtil.getString(subscription, "id") : null;
        String stream = subscriptions.get(subId);
        if (stream == null) {
            // Possibly unsubscribed already
            return;
        }
        JSONObject event;
        try {
            event = (JSONObject) new JSONParser().parse(JSONUtil.getString(notification, "pubsub"));
        }
        catch (Exception ex) {
            parseError("Invalid pubsub data");
            return;
        }
        String eventType = JSONUtil.getString(event, "type");
        if (eventType == null) {
            parseError("Event without type");
            return;
        }
        switch (eventType) {
            case "reward-redeemed":
            case "redemption-status-update":
            case "automatic-reward-redeemed":
                HermesRedemption redemption = HermesRedemption.parse(eventType, (JSONObject) event.get("data"));
                if (redemption != null) {
                    parseErrors = 0;
                    String key = redemption.type+" "+redemption.redemptionId+" "+redemption.status;
                    if (recentEvents.add(key)) {
                        result.add(new AbstractMap.SimpleImmutableEntry<>(stream, redemption));
                    }
                    else {
                        LOGGER.info("[Hermes] Ignored duplicate: "+redemption);
                    }
                }
                else if (eventType.equals("reward-redeemed")) {
                    // The others may also just be intentionally ignored
                    parseError("Unexpected redemption data");
                }
                break;
        }
    }

    private void parseError(String info) {
        parseErrors++;
        LOGGER.warning("[Hermes] "+info+" ("+parseErrors+"/"+MAX_PARSE_ERRORS+")");
        if (parseErrors >= MAX_PARSE_ERRORS) {
            fail("Unexpected data received ("+info+")");
        }
    }

    private class HermesConnection extends JWSClient {

        HermesConnection(URI server) {
            super(server);
        }

        @Override
        public void handleConnect(JWSClient c) {
            connected(this);
        }

        @Override
        public void handleDisconnect(int code) {
            handleDisconnect(code, null);
        }

        @Override
        public void handleDisconnect(int code, String reason) {
            // Check outside of lock
            boolean online = isOnline.getAsBoolean();
            disconnected(this, code, reason, online);
        }

        @Override
        public void handleReceived(String text) {
            List<Map.Entry<String, HermesRedemption>> result = new ArrayList<>();
            received(this, text, result);
            for (Map.Entry<String, HermesRedemption> entry : result) {
                listener.redemption(entry.getKey(), entry.getValue());
            }
        }

    }

}
