
package chatty.util.api.eventsub.payloads;

import chatty.util.JSONUtil;
import chatty.util.StringUtil;
import chatty.util.api.eventsub.Payload;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

/**
 * Payload for "channel.bits.use". Only Power-Ups (including Custom Power-Ups)
 * are decoded, since Cheers are already received through chat.
 *
 * @author tduva
 */
public class BitsUsePayload extends Payload {

    public final String stream;
    public final String username;
    public final String displayName;
    public final int bits;
    /**
     * Power-Up type, e.g. "message_effect", "celebration",
     * "gigantify_an_emote".
     */
    public final String powerUpType;
    /**
     * May be null.
     */
    public final String emoteName;
    /**
     * May be null.
     */
    public final String messageText;
    /**
     * Emotes in messageText in the IRC "emotes" tag format, may be null.
     */
    public final String emotesTag;
    /**
     * Whether this is a Custom Power-Up (created by the broadcaster).
     */
    public final boolean isCustom;
    /**
     * The title of the Custom Power-Up, may be null.
     */
    public final String customTitle;
    /**
     * The id of custom rewards.
     */
    public final String customRewardId;

    public BitsUsePayload(String stream, String username, String displayName,
            int bits, String powerUpType, String emoteName, String messageText,
            String emotesTag, boolean isCustom, String customTitle, String customRewardId   ) {
        this.emotesTag = emotesTag;
        this.isCustom = isCustom;
        this.customTitle = customTitle;
        this.customRewardId = customRewardId;
        this.stream = stream;
        this.username = username;
        this.displayName = displayName;
        this.bits = bits;
        this.powerUpType = powerUpType;
        this.emoteName = emoteName;
        this.messageText = messageText;
    }

    public static BitsUsePayload decode(JSONObject payload) {
        JSONObject event = (JSONObject) payload.get("event");
        if (event == null) {
            return null;
        }
        String type = JSONUtil.getString(event, "type");
        if (!"power_up".equals(type) && !"custom_power_up".equals(type)) {
            // Cheers (and anything else) are ignored
            return null;
        }
        String stream = JSONUtil.getString(event, "broadcaster_user_login");
        String username = JSONUtil.getString(event, "user_login");
        String displayName = JSONUtil.getString(event, "user_name");
        int bits = JSONUtil.getInteger(event, "bits", 0);

        String powerUpType = null;
        String emoteName = null;
        Object powerUpObj = event.get("power_up");
        if (powerUpObj instanceof JSONObject) {
            JSONObject powerUp = (JSONObject) powerUpObj;
            powerUpType = JSONUtil.getString(powerUp, "type");
            Object emoteObj = powerUp.get("emote");
            if (emoteObj instanceof JSONObject) {
                emoteName = JSONUtil.getString((JSONObject) emoteObj, "name");
            }
        }
        if ("gigantify_an_emote".equals(powerUpType)
                || "message_effect".equals(powerUpType)) {
            // Already shows up in chat with an appropriate note
            return null;
        }

        String customTitle = null;
        String customRewardId = null;
        Object customPowerUpObj = event.get("custom_power_up");
        if (customPowerUpObj instanceof JSONObject) {
            customTitle = JSONUtil.getString((JSONObject) customPowerUpObj, "title");
            customRewardId = JSONUtil.getString((JSONObject) customPowerUpObj, "reward_id");
        }

        String messageText = null;
        String emotesTag = null;
        Object messageObj = event.get("message");
        if (messageObj instanceof JSONObject) {
            messageText = JSONUtil.getString((JSONObject) messageObj, "text");
            emotesTag = makeEmotesTag((JSONObject) messageObj, messageText);
        }

        if (!StringUtil.isNullOrEmpty(stream, username)) {
            return new BitsUsePayload(stream, username, displayName, bits,
                    powerUpType, emoteName, messageText, emotesTag,
                    "custom_power_up".equals(type), customTitle, customRewardId);
        }
        return null;
    }

    /**
     * Turn the message fragments into a value in the same format as the IRC
     * "emotes" tag ("id:start-end,start-end/id2:start-end"), with indices
     * counted in code points.
     *
     * @param message The message object
     * @param messageText The message text, used to check that the fragments
     * match the text
     * @return The emotes tag value, or null if there are no emotes or the
     * fragments don't match the text
     */
    private static String makeEmotesTag(JSONObject message, String messageText) {
        if (StringUtil.isNullOrEmpty(messageText)) {
            return null;
        }
        Object fragmentsObj = message.get("fragments");
        if (!(fragmentsObj instanceof JSONArray)) {
            return null;
        }
        // Keep order of emotes for consistent output
        Map<String, List<String>> ranges = new LinkedHashMap<>();
        StringBuilder fullText = new StringBuilder();
        int pos = 0;
        for (Object fragmentObj : (JSONArray) fragmentsObj) {
            if (!(fragmentObj instanceof JSONObject)) {
                return null;
            }
            JSONObject fragment = (JSONObject) fragmentObj;
            String text = JSONUtil.getString(fragment, "text");
            if (text == null) {
                return null;
            }
            int length = text.codePointCount(0, text.length());
            Object emoteObj = fragment.get("emote");
            if ("emote".equals(JSONUtil.getString(fragment, "type"))
                    && emoteObj instanceof JSONObject
                    && length > 0) {
                String id = JSONUtil.getString((JSONObject) emoteObj, "id");
                if (!StringUtil.isNullOrEmpty(id)) {
                    ranges.computeIfAbsent(id, k -> new ArrayList<>())
                            .add(pos + "-" + (pos + length - 1));
                }
            }
            fullText.append(text);
            pos += length;
        }
        if (ranges.isEmpty() || !fullText.toString().equals(messageText)) {
            return null;
        }
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : ranges.entrySet()) {
            result.add(entry.getKey() + ":" + StringUtil.join(entry.getValue(), ","));
        }
        return StringUtil.join(result, "/");
    }

    /**
     * Turn the Power-Up type into a readable name.
     *
     * @return The name, never null
     */
    public String getPowerUpName() {
        if (isCustom) {
            return StringUtil.isNullOrEmpty(customTitle) ? "Custom Power-Up" : customTitle;
        }
        if (powerUpType == null) {
            return "Power-Up";
        }
        switch (powerUpType) {
            case "message_effect":
                return "Message Effect";
            case "celebration":
                return "On-Screen Celebration";
            case "gigantify_an_emote":
                return "Gigantify an Emote";
        }
        return powerUpType;
    }

    @Override
    public String toString() {
        return String.format("BitsUse[%s used %s (%d bits)]",
                username, isCustom ? "custom:"+customTitle : powerUpType, bits);
    }

}
