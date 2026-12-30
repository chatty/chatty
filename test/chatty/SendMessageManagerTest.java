
package chatty;

import chatty.util.api.SendMessageResult;
import chatty.util.history.QueuedMessage;
import chatty.util.irc.MsgTags;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import org.junit.Test;
import static org.junit.Assert.*;

public class SendMessageManagerTest {
    
    private static final long NO_TIMEOUT = 60*1000;
    
    private final User user = new User("me", Room.createRegular("#channel"));
    
    private final List<String> sent = Collections.synchronizedList(new ArrayList<>());
    private final List<Consumer<SendMessageResult>> results = Collections.synchronizedList(new ArrayList<>());
    private final List<String> events = Collections.synchronizedList(new ArrayList<>());
    
    private SendMessageManager create(long timeout) {
        return new SendMessageManager((stream, text, replyTo, listener) -> {
            sent.add(stream+":"+text);
            results.add(listener);
        }, new SendMessageManager.Listener() {
            
            @Override
            public void printMessage(QueuedMessage message) {
                events.add("print "+message.tags.getId());
            }

            @Override
            public void messageSent(User user, String tempMsgId, String msgId) {
                events.add("sent "+tempMsgId+" "+msgId);
            }

            @Override
            public void messageFailed(User user, String tempMsgId, String reason, boolean unconfirmed) {
                events.add((unconfirmed ? "unconfirmed " : "failed ")+tempMsgId);
            }
        }, timeout);
    }
    
    private void send(SendMessageManager m, String text) {
        m.sendApiMessage(m.createTempMsgId(), user, text, "parent");
    }
    
    private boolean receive(SendMessageManager m, String id, String text) {
        return m.shouldIgnoreMessage(user, text,
                MsgTags.create("id", id, "reply-parent-msg-id", "parent"), false);
    }
    
    private static SendMessageResult ok(String id) {
        return SendMessageResult.parse("{\"data\":[{\"message_id\":\""+id+"\",\"is_sent\":true}]}");
    }
    
    private static SendMessageResult dropped() {
        return SendMessageResult.parse("{\"data\":[{\"message_id\":\"\",\"is_sent\":false,"
                + "\"drop_reason\":{\"code\":\"a\",\"message\":\"b\"}}]}");
    }
    
    private static SendMessageResult error() {
        return SendMessageResult.error(403, "e");
    }
    
    @Test
    public void resultFirst() {
        SendMessageManager m = create(NO_TIMEOUT);
        send(m, "hi");
        results.get(0).accept(ok("a"));
        assertTrue(receive(m, "a", "@other hi"));
        assertFalse(receive(m, "b", "from browser"));
        assertEquals(Arrays.asList("sent 0 a"), events);
    }
    
    @Test
    public void receivedFirst() {
        SendMessageManager m = create(NO_TIMEOUT);
        send(m, "hi");
        assertTrue(receive(m, "a", "@other hi"));
        assertTrue(receive(m, "b", "from browser"));
        results.get(0).accept(ok("a"));
        assertEquals(Arrays.asList("sent 0 a", "print b"), events);
        // Id was already used up
        assertFalse(receive(m, "a", "@other hi"));
    }
    
    @Test
    public void identicalMessagesSentInOrder() {
        SendMessageManager m = create(NO_TIMEOUT);
        send(m, "hi");
        send(m, "hi");
        send(m, "third");
        assertEquals(Arrays.asList("channel:hi"), sent);
        results.get(0).accept(ok("a"));
        results.get(1).accept(ok("b"));
        results.get(2).accept(ok("c"));
        assertEquals(Arrays.asList("channel:hi", "channel:hi", "channel:third"), sent);
        assertTrue(receive(m, "a", "@other hi"));
        assertTrue(receive(m, "b", "@other hi"));
        assertTrue(receive(m, "c", "@other third"));
        assertFalse(receive(m, "d", "@other hi"));
    }
    
    @Test
    public void failedDoesNotBlock() {
        SendMessageManager m = create(NO_TIMEOUT);
        send(m, "hi");
        send(m, "next");
        assertTrue(receive(m, "x", "from browser"));
        results.get(0).accept(dropped());
        assertEquals(Arrays.asList("failed 0", "print x"), events);
        assertEquals(2, sent.size());
    }
    
    @Test
    public void clientErrorIsNotUnconfirmed() {
        assertFalse(SendMessageResult.error(401, "x").isUnconfirmed);
        assertTrue(SendMessageResult.error(-1, null).isUnconfirmed);
    }
    
    @Test
    public void errorOutputsErrorMessage() {
        SendMessageManager m = create(NO_TIMEOUT);
        send(m, "abc");
        results.get(0).accept(error());
        assertEquals(Arrays.asList("failed 0"), events);
    }
    
    @Test
    public void timeoutReleasesChannel() throws InterruptedException {
        SendMessageManager m = create(100);
        send(m, "hi");
        send(m, "next");
        assertTrue(receive(m, "x", "from browser"));
        for (int i = 0; i < 100 && sent.size() < 2; i++) {
            Thread.sleep(20);
        }
        assertEquals(2, sent.size());
        assertEquals(Arrays.asList("unconfirmed 0", "print x"), events.subList(0, 2));
        // Late result still applies
        results.get(0).accept(ok("a"));
        assertTrue(events.contains("sent 0 a"));
        assertTrue(receive(m, "a", "@other hi"));
    }
    
}
