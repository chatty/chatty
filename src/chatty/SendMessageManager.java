
package chatty;

import chatty.util.Debugging;
import chatty.util.SpecialMap;
import chatty.util.api.SendMessageResult;
import chatty.util.history.QueuedMessage;
import chatty.util.irc.MsgTags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Sending message through the API causes a message to be received back.
 * Displaying that message would cause a small delay between the user action and
 * the message appearing. Instead, the message is output immediately as before,
 * with the received message then not being shown.
 *
 * Since the Message ID is received from the API request only after a small
 * delay, and it may not be guaranteed that it is received before the chat
 * message is received, ignoring the message requires a two step process:
 * 1. Holding all received local user messages as long as a request is pending
 * 2. Ignoring a specific message id once the request is completed, and
 * outputting any messages held in the meantime that were received from another
 * client by the local user
 *
 * Messages are added to a queue if a request is still pending, so that the
 * order of messages doesn't get messed up by simultaneous requests. Not sure
 * how much of an issue that actually would be.
 * 
 * In case a request is not completed a timeout clears up the request, so that
 * messages are not held forever.
 * 
 * @author tduva
 */
public class SendMessageManager {
    
    /**
     * How long a request can prevent received messages from being output and
     * further messages from being sent.
     */
    private static final long REQUEST_TIMEOUT = TimeUnit.SECONDS.toMillis(15);
    
    /**
     * How long to wait for a message to be received back.
     */
    private static final long RECEIVE_TIMEOUT = TimeUnit.MINUTES.toMillis(2);

    private final Object LOCK = new Object();
    
    private int tempMsgIdCounter = 0;
    
    /**
     * Waiting for the request result, per channel.
     */
    private final Map<String, MessageSendRequest> requestPending = new HashMap<>();
    
    /**
     * Messages waiting their turn to be sent, per channel.
     */
    private final SpecialMap<String, Queue<MessageSendRequest>> sendQueue = new SpecialMap<>(new HashMap<>(), () -> new ArrayDeque<>());
    
    /**
     * Ids of sent messages that have not been received back yet, with the time
     * they were added.
     */
    private final Map<String, Long> ignoreByMsgId = new HashMap<>();
    
    /**
     * Received messages held while a request is active, by channel.
     */
    private final SpecialMap<String, List<QueuedMessage>> heldMessages = new SpecialMap<>(new HashMap<>(), () -> new ArrayList<>());
    
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "SendMessageTimeout");
        thread.setDaemon(true);
        return thread;
    });
    
    private final Sender sender;
    private final Listener listener;
    private final long requestTimeout;
    
    public SendMessageManager(Sender sender, Listener listener) {
        this(sender, listener, REQUEST_TIMEOUT);
    }
    
    protected SendMessageManager(Sender sender, Listener listener, long requestTimeout) {
        this.sender = sender;
        this.listener = listener;
        this.requestTimeout = requestTimeout;
    }
    
    /**
     * Create a temporary id that the message can be identified with until the
     * actual id is returned from the API request.
     * 
     * @return A temp message id unique within this instance/session
     */
    public String createTempMsgId() {
        synchronized (LOCK) {
            return String.valueOf(tempMsgIdCounter++);
        }
    }
    
    /**
     * Send a message. May wait for other messages to be send first.
     * 
     * @param tempMsgId From {@link #createTempMsgId()}
     * @param user The local user in the channel to send the message to
     * @param text The text to send
     * @param replyToMsgId The id of the message to reply to, or {@code null}
     */
    public void sendApiMessage(String tempMsgId, User user, String text, String replyToMsgId) {
        MessageSendRequest message = new MessageSendRequest(tempMsgId, user, text, replyToMsgId);
        synchronized (LOCK) {
            if (requestPending.containsKey(message.channel)) {
                sendQueue.getPut(message.channel).add(message);
                return;
            }
            requestPending.put(message.channel, message);
        }
        send(message);
    }
    
    private void send(MessageSendRequest message) {
        timer.schedule(() -> handleTimeout(message), requestTimeout, TimeUnit.MILLISECONDS);
        sender.send(Helper.toStream(message.channel), message.text, message.replyToMsgId,
                result -> handleResult(message, result));
    }
    
    private void handleTimeout(MessageSendRequest message) {
        List<Runnable> actions = new ArrayList<>();
        synchronized (LOCK) {
            // May have already completed
            if (requestPending.get(message.channel) != message) {
                return;
            }
            debugStatus("handleTimeout");
            actions.add(() -> listener.messageFailed(message.user, message.tempMsgId, "No response from Twitch", true));
            completePendingRequestLOCK(message, actions);
        }
        actions.forEach(Runnable::run);
    }
    
    private void handleResult(MessageSendRequest message, SendMessageResult result) {
        List<Runnable> actions = new ArrayList<>();
        synchronized (LOCK) {
            debugStatus("handleResult");
            if (result.wasSent) {
                boolean notIgnoredYet = result.msgId != null && !removeHeld(message.channel, result.msgId);
                if (notIgnoredYet) {
                    removeOldIgnored();
                    ignoreByMsgId.put(result.msgId, System.currentTimeMillis());
                }
                actions.add(() -> listener.messageSent(message.user, message.tempMsgId, result.msgId));
            }
            else {
                actions.add(() -> listener.messageFailed(message.user, message.tempMsgId, result.dropReasonMessage, result.isUnconfirmed));
            }
            
            if (requestPending.get(message.channel) == message) {
                // Release held messages and send next
                completePendingRequestLOCK(message, actions);
            }
        }
        actions.forEach(Runnable::run);
    }
    
    /**
     * Output held messages and send the next message.
     * 
     * The held messages were all received before the next message is sent, so
     * they don't have to be held any longer.
     */
    private void completePendingRequestLOCK(MessageSendRequest message, List<Runnable> actions) {
        requestPending.remove(message.channel);
        List<QueuedMessage> held = heldMessages.remove(message.channel);
        if (held != null) {
            // Output all held messages
            for (QueuedMessage m : held) {
                actions.add(() -> listener.printMessage(m));
            }
        }
        Queue<MessageSendRequest> queueForChannel = sendQueue.get(message.channel);
        if (queueForChannel != null) {
            MessageSendRequest next = queueForChannel.poll();
            if (queueForChannel.isEmpty()) {
                sendQueue.remove(message.channel);
            }
            if (next != null) {
                requestPending.put(next.channel, next);
                actions.add(() -> send(next));
            }
        }
    }
    
    private boolean removeHeld(String channel, String msgId) {
        List<QueuedMessage> messages = heldMessages.get(channel);
        return messages != null && messages.removeIf(m -> msgId.equals(m.tags.getId()));
    }
    
    /**
     * Sent messages may never be received back, for example if the connection
     * to chat was lost.
     */
    private void removeOldIgnored() {
        long now = System.currentTimeMillis();
        ignoreByMsgId.values().removeIf(time -> now - time > RECEIVE_TIMEOUT);
    }
    
    /**
     * Check if the given message should be ignored (should have already checked
     * that it is indeed a local user message). The message may be held, to be
     * output later if the msg id hasn't been received yet.
     * 
     * @param user
     * @param text
     * @param tags
     * @param action
     * @return 
     */
    public boolean shouldIgnoreMessage(User user, String text, MsgTags tags, boolean action) {
        boolean ignore;
        synchronized (LOCK) {
            debugStatus("shouldIgnore");
            MessageSendRequest requestPendingMessage = requestPending.get(user.getChannel());
            ignore = requestPendingMessage != null;
            // Ignore by actual ID
            if (ignoreByMsgId.remove(tags.getId()) != null) {
                ignore = true;
            }
            else if (requestPendingMessage != null) {
                heldMessages.getPut(user.getChannel()).add(new QueuedMessage(user, text, action, tags));
            }
        }
        return ignore;
    }
    
    private void debugStatus(String where) {
        Debugging.println("sendMsg", "[%s] Pending: %s Waiting: %s Ignore: %s Held: %s",
                where, requestPending, sendQueue, ignoreByMsgId, heldMessages);
    }
    
    private static class MessageSendRequest {
        
        private final String tempMsgId;
        private final User user;
        private final String channel;
        private final String text;
        private final String replyToMsgId;
        
        private MessageSendRequest(String tempMsgId, User user, String text, String replyToMsgId) {
            this.tempMsgId = tempMsgId;
            this.user = user;
            this.channel = user.getChannel();
            this.text = text;
            this.replyToMsgId = replyToMsgId;
        }
        
        @Override
        public String toString() {
            return tempMsgId+":"+text;
        }
        
    }
    
    public interface Sender {
        
        public void send(String stream, String text, String replyToMsgId, Consumer<SendMessageResult> listener);
        
    }
    
    public interface Listener {
        
        /**
         * Output a message that was held and turned out to not be an echo from
         * a message sent through this client (or a timeout happened).
         *
         * @param message 
         */
        public void printMessage(QueuedMessage message);
        
        /**
         * The message was sent. This can be called after
         * {@code messageFailed()} if the message was unconfirmed.
         * 
         * @param user
         * @param tempMsgId
         * @param msgId The actual message id, may be null
         */
        public void messageSent(User user, String tempMsgId, String msgId);
        
        /**
         * The message was not sent.
         * 
         * @param user
         * @param tempMsgId
         * @param reason May be null
         * @param unconfirmed If true, the message may have been sent anyway
         */
        public void messageFailed(User user, String tempMsgId, String reason, boolean unconfirmed);
        
    }
    
}
