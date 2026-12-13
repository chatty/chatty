
package chatty.util.api.eventsub;

import static org.junit.Assert.*;
import org.junit.Test;

public class TopicTest {
    
    @Test
    public void testRetryDelay() {
        Topic topic = new TestTopic();
        assertTrue(topic.shouldRequest());
        
        // Limit errors
        int[] expected = {30, 60, 120, 240, 480, 600, 600};
        for (int i = 0; i < expected.length; i++) {
            topic.increaseLimitErrorCount();
            assertEquals(i + 1, topic.getLimitErrorCount());
            assertEquals(expected[i], topic.getRetryDelay());
            assertFalse(topic.shouldRequest());
        }
        for (int i = 0; i < 100; i++) {
            topic.increaseLimitErrorCount();
        }
        assertEquals(600, topic.getRetryDelay());
        
        // Other errors, unaffected by previous limit errors
        topic.increaseErrorCount();
        assertEquals(0, topic.getLimitErrorCount());
        assertEquals(10, topic.getRetryDelay());
        topic.increaseErrorCount();
        assertEquals(100, topic.getRetryDelay());
        
        // Successfully registered
        topic.resetErrors();
        assertTrue(topic.shouldRequest());
        topic.increaseLimitErrorCount();
        assertEquals(30, topic.getRetryDelay());
    }
    
    private static class TestTopic extends Topic {

        @Override
        public Topic copy() {
            return new TestTopic();
        }

        @Override
        public String make(String sessionId) {
            return null;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void request() {
        }

        @Override
        public int getExpectedCost() {
            return 0;
        }
        
    }
    
}
