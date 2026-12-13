
package chatty;

import chatty.gui.components.textpane.UserNotice;
import chatty.util.irc.MsgTags;
import javax.swing.Timer;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

public class PointsMergeTest {
    
    private static final Room ROOM = Room.createRegular("#test");
    
    @After
    public void cleanUp() {
        Helper.pointsMerge.clear();
    }
    
    @Test
    public void mergesSameRedemption() {
        UserNotice irc = irc("alice", "R1", "Hello");
        UserNotice eventSub = eventSub("alice", "R1", "Hello ");
        
        addPending(irc);
        assertMerged(Helper.findPointsMerge(eventSub));
        assertTrue(Helper.pointsMerge.isEmpty());
        
        addPending(eventSub);
        assertMerged(Helper.findPointsMerge(irc));
        assertTrue(Helper.pointsMerge.isEmpty());
    }
    
    private static void assertMerged(UserNotice result) {
        assertEquals("alice", result.user.getName());
        assertEquals("eventsub info", result.infoText);
        assertEquals("Hello", result.attachedMessage);
    }
    
    @Test
    public void keepsSeparateRedemptions() {
        addPending(irc("alice", "R1", "Hello"));
        // Different user
        assertNull(Helper.findPointsMerge(irc("bob", "R1", "Hi")));
        assertNull(Helper.findPointsMerge(eventSub("bob", "R1", "Hi")));
        // Same source
        assertNull(Helper.findPointsMerge(irc("alice", "R1", "Hello again")));
        // Different reward
        assertNull(Helper.findPointsMerge(eventSub("alice", "R2", "Hello")));
        assertEquals(1, Helper.pointsMerge.size());
    }
    
    @Test
    public void mergesOldestAndKeepsOtherTimers() {
        addPending(irc("alice", "R1", "First"));
        Timer second = addPending(irc("alice", "R1", "Second"));
        second.start();
        try {
            assertEquals("First", Helper.findPointsMerge(eventSub("alice", "R1", "First")).attachedMessage);
            assertTrue(second.isRunning());
            assertEquals(1, Helper.pointsMerge.size());
        }
        finally {
            second.stop();
        }
    }
    
    private static Timer addPending(UserNotice notice) {
        Timer timer = new Timer(60*60*1000, e -> {});
        Helper.pointsMerge.put(notice, timer);
        return timer;
    }
    
    private static UserNotice irc(String user, String rewardId, String message) {
        return new UserNotice("Points", new User(user, ROOM), "irc info", message,
                MsgTags.create("custom-reward-id", rewardId));
    }
    
    private static UserNotice eventSub(String user, String rewardId, String message) {
        return new UserNotice("Points", new User(user, ROOM), "eventsub info", message,
                MsgTags.create("custom-reward-id", rewardId, "chatty-source", "eventsub"));
    }
    
}
