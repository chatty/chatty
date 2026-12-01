
package chatty.util.api.hermes;

import chatty.util.JSONUtil;
import chatty.util.StringUtil;
import java.util.Locale;
import org.json.simple.JSONObject;

/**
 * A Channel Points redemption (or status update of one) received through
 * Hermes.
 *
 * @author tduva
 */
public class HermesRedemption {

    public enum Type {
        /**
         * A custom reward was redeemed.
         */
        REDEEMED,
        /**
         * An automatic reward that doesn't show up in chat (emote unlocks) was
         * redeemed.
         */
        AUTOMATIC,
        /**
         * The status of a custom reward redemption changed (e.g. fulfilled or
         * canceled).
         */
        STATUS_UPDATE
    }

    public final Type type;
    public final String channelId;
    public final String redemptionId;
    public final String userLogin;
    public final String rewardId;
    public final String rewardTitle;
    public final int cost;
    public final String userInput;
    public final String status;

    private HermesRedemption(Type type, String channelId, String redemptionId,
                             String userLogin, String rewardId,
                             String rewardTitle, int cost, String userInput,
                             String status) {
        this.type = type;
        this.channelId = channelId;
        this.redemptionId = redemptionId;
        this.userLogin = userLogin;
        this.rewardId = rewardId;
        this.rewardTitle = rewardTitle;
        this.cost = cost;
        this.userInput = userInput;
        this.status = status;
    }

    /**
     * Parse an event of the "community-points-channel-v1" topic.
     *
     * @param eventType The type of the event ("reward-redeemed" etc.)
     * @param data The "data" object of the event
     * @return The redemption, or null if the data doesn't contain the expected
     * values
     */
    public static HermesRedemption parse(String eventType, JSONObject data) {
        if (data == null) {
            return null;
        }
        JSONObject redemption = (JSONObject) data.get("redemption");
        if (redemption == null) {
            return null;
        }
        JSONObject user = (JSONObject) redemption.get("user");
        JSONObject reward = (JSONObject) redemption.get("reward");
        if (user == null || reward == null) {
            return null;
        }
        String channelId = JSONUtil.getString(redemption, "channel_id");
        String redemptionId = JSONUtil.getString(redemption, "id");
        String login = JSONUtil.getString(user, "login");
        int cost = JSONUtil.getInteger(reward, "cost", 0);
        String status = JSONUtil.getString(redemption, "status");
        if (StringUtil.isNullOrEmpty(channelId, redemptionId, login)) {
            return null;
        }
        switch (eventType) {
            case "reward-redeemed":
            case "redemption-status-update":
                String rewardId = JSONUtil.getString(reward, "id");
                String title = JSONUtil.getString(reward, "title");
                if (StringUtil.isNullOrEmpty(rewardId, title)) {
                    return null;
                }
                String userInput = JSONUtil.getString(redemption, "user_input");
                if (StringUtil.isNullOrEmpty(userInput)) {
                    userInput = null;
                }
                Type type = eventType.equals("reward-redeemed") ? Type.REDEEMED : Type.STATUS_UPDATE;
                if (type == Type.STATUS_UPDATE && StringUtil.isNullOrEmpty(status)) {
                    return null;
                }
                return new HermesRedemption(type, channelId, redemptionId,
                        login, rewardId, title, cost, userInput,
                        status != null ? status.toLowerCase(Locale.ROOT) : null);
            case "automatic-reward-redeemed":
                String rewardType = JSONUtil.getString(reward, "reward_type");
                if (StringUtil.isNullOrEmpty(rewardType)) {
                    return null;
                }
                String automaticTitle = getAutomaticRewardTitle(rewardType);
                if (automaticTitle == null) {
                    // Rewards that are visible in chat anyway (e.g. highlighted message)
                    return null;
                }
                return new HermesRedemption(Type.AUTOMATIC, channelId, redemptionId,
                        login, rewardType, automaticTitle, cost, null, null);
        }
        return null;
    }

    /**
     * Only automatic rewards that don't result in a chat message.
     *
     * @param rewardType
     * @return The title, or null if this type of reward shouldn't be output
     */
    private static String getAutomaticRewardTitle(String rewardType) {
        switch (rewardType) {
            case "RANDOM_SUB_EMOTE_UNLOCK":
                return "Unlock a Random Sub Emote";
            case "CHOSEN_SUB_EMOTE_UNLOCK":
                return "Choose an Emote to Unlock";
            case "CHOSEN_MODIFIED_SUB_EMOTE_UNLOCK":
                return "Modify a Single Emote";
        }
        return null;
    }

    @Override
    public String toString() {
        return String.format("%s[%s/%s %s '%s' %d %s]",
                type, channelId, redemptionId, userLogin, rewardTitle, cost, status);
    }

}
