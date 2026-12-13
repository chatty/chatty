
package chatty.util.api.eventsub;

import chatty.util.ElapsedTime;
import java.util.concurrent.ThreadLocalRandom;

/**
 *
 * @author tduva
 */
public abstract class Topic {
    
    private int cost = 0;
    private int errorCount = 0;
    private int limitErrorCount = 0;
    private ElapsedTime lastError;
    
    public int getCost() {
        return cost;
    }
    
    public void setCost(int cost) {
        this.cost = cost;
    }
    
    private String id;
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public boolean shouldRequest() {
        if (lastError == null) {
            return true;
        }
        int delaySeconds = getRetryDelay() + ThreadLocalRandom.current().nextInt(10);
        return lastError.secondsElapsed(delaySeconds);
    }
    
    /**
     * The minimum number of seconds to wait after the last error.
     * 
     * @return 
     */
    int getRetryDelay() {
        if (limitErrorCount > 0) {
            return (int) Math.min(3600, 40 * Math.pow(2, limitErrorCount - 1));
        }
        return Math.min(3600, (int) Math.pow(10, errorCount));
    }
    
    public void increaseErrorCount() {
        errorCount++;
        limitErrorCount = 0;
        updateLastError();
    }
    
    /**
     * For when a subscription limit was reached. This can be temporary (e.g.
     * subscriptions of a lost connection still being counted for a while), so
     * the time between retries doesn't increase as much as for other errors.
     */
    public void increaseLimitErrorCount() {
        limitErrorCount++;
        updateLastError();
    }
    
    /**
     * How many times in a row a subscription limit was reached.
     * 
     * @return 
     */
    public int getLimitErrorCount() {
        return limitErrorCount;
    }
    
    /**
     * To be called when the topic was successfully registered.
     */
    public void resetErrors() {
        errorCount = 0;
        limitErrorCount = 0;
        lastError = null;
    }
    
    private void updateLastError() {
        if (lastError == null) {
            lastError = new ElapsedTime(true);
        }
        else {
            lastError.set();
        }
    }
    
    public abstract Topic copy();

    /**
     * Create the full topic name, including any data required for it.
     *
     * @param sessionId
     * @return The full topic name, or null if data is missing
     */
    public abstract String make(String sessionId);

    public abstract boolean isReady();

    /**
     * Request any data for this topic.
     */
    public abstract void request();

    public abstract int getExpectedCost();
}
