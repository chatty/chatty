
package chatty.util.api;

import chatty.util.JSONUtil;
import java.util.logging.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

/**
 *
 * @author tduva
 */
public class SendMessageResult {

    private static final Logger LOGGER = Logger.getLogger(SendMessageResult.class.getName());
    
    public final boolean wasSent;
    public final String msgId;
    public final String dropReasonMessage;
    
    /**
     * If true, {@code wasSent} is false, but the message may have been sent
     * anyway, for example when the connection was lost before a response was
     * received.
     */
    public final boolean isUnconfirmed;
    
    protected SendMessageResult(boolean ok, String msgId, String dropReasonMessage) {
        this(ok, msgId, dropReasonMessage, false);
    }
    
    private SendMessageResult(boolean ok, String msgId, String dropReasonMessage, boolean isUnconfirmed) {
        this.wasSent = ok;
        this.msgId = msgId;
        this.dropReasonMessage = dropReasonMessage;
        this.isUnconfirmed = isUnconfirmed;
    }
    
    /**
     * Create a result based on an error response.
     * 
     * @param responseCode The HTTP response code, or -1 if there was no response
     * @param errorText May be null
     * @return 
     */
    public static SendMessageResult error(int responseCode, String errorText) {
        boolean isUnconfirmed = responseCode == -1 || responseCode >= 500;
        String message = responseCode == -1
                ? "No response from Twitch"
                : String.format("Error %s (%s)", responseCode, errorText);
        return new SendMessageResult(false, null, message, isUnconfirmed);
    }
    
    public static SendMessageResult parse(String json) {
        try {
            JSONParser parser = new JSONParser();
            JSONObject root = (JSONObject) parser.parse(json);
            JSONArray data = (JSONArray) root.get("data");
            JSONObject actualData = (JSONObject) data.get(0);
            String msgId = JSONUtil.getString(actualData, "message_id");
            boolean isOk = JSONUtil.getBoolean(actualData, "is_sent", false);
            JSONObject dropReason = (JSONObject) actualData.get("drop_reason");
            String dropCode = null;
            String dropMessage = null;
            if (dropReason != null) {
                dropCode = JSONUtil.getString(dropReason, "code");
                dropMessage = JSONUtil.getString(dropReason, "message");
            }
            return new SendMessageResult(isOk, msgId, dropMessage);
        }
        catch (Exception ex) {
            LOGGER.warning("Failed sending message: "+ex);
        }
        return new SendMessageResult(false, null, "Invalid response from Twitch", true);
    }
    
}
