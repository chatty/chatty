
package chatty;

import chatty.util.StringUtil;
import chatty.util.settings.Settings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Additional Twitch accounts (besides the main login), and which channels
 * should be joined with which account.
 *
 * <p>
 * Each additional account gets its own chat connection (see
 * {@link ConnectionManager}), so it can for example be used in channels where
 * the main account is not allowed to chat.
 *
 * <p>
 * The login data is stored in the "login" settings file, like the main login.
 */
public class AccountManager {

    private static final String TOKENS = "accountTokens";
    private static final String USER_IDS = "accountUserIds";
    private static final String SCOPES = "accountScopes";
    private static final String CHANNEL_ACCOUNTS = "channelAccounts";

    public static class Account {

        public final String username;
        public final String userId;
        public final String token;
        public final Set<String> scopes;

        private Account(String username, String userId, String token, Set<String> scopes) {
            this.username = username;
            this.userId = userId;
            this.token = token;
            this.scopes = Collections.unmodifiableSet(scopes);
        }

        public boolean hasScope(String scope) {
            return scopes.contains(scope);
        }

        @Override
        public String toString() {
            return username;
        }

    }

    private final Settings settings;

    public AccountManager(Settings settings) {
        this.settings = settings;
    }

    /**
     * All additional accounts, sorted by name.
     *
     * @return A new List, may be empty but never null
     */
    public synchronized List<Account> getAccounts() {
        List<Account> result = new ArrayList<>();
        Set<String> names = new TreeSet<>(getMap(TOKENS).keySet());
        for (String username : names) {
            Account account = getAccount(username);
            if (account != null) {
                result.add(account);
            }
        }
        return result;
    }

    public synchronized boolean hasAccounts() {
        return !getMap(TOKENS).isEmpty();
    }

    /**
     * Get the additional account with the given name.
     *
     * @param username The name of the account (case-insensitive)
     * @return The account, or null if no additional account with that name
     * exists
     */
    public synchronized Account getAccount(String username) {
        username = normalizeName(username);
        if (username == null) {
            return null;
        }
        Object token = settings.mapGet(TOKENS, username);
        if (!(token instanceof String) || ((String) token).isEmpty()) {
            return null;
        }
        Object userId = settings.mapGet(USER_IDS, username);
        Object scopes = settings.mapGet(SCOPES, username);
        return new Account(username,
                userId instanceof String ? (String) userId : "",
                (String) token,
                parseScopes(scopes instanceof String ? (String) scopes : ""));
    }

    public synchronized boolean hasAccount(String username) {
        return getAccount(username) != null;
    }

    /**
     * Add or update an additional account.
     *
     * @param username The account name
     * @param userId The account user id
     * @param token The access token (without "oauth:")
     * @param scopes The scopes of the token
     */
    public synchronized void putAccount(String username, String userId,
            String token, Collection<String> scopes) {
        username = normalizeName(username);
        if (username == null || StringUtil.isNullOrEmpty(token)) {
            return;
        }
        settings.mapPut(TOKENS, username, token);
        settings.mapPut(USER_IDS, username, userId != null ? userId : "");
        settings.mapPut(SCOPES, username, scopes != null ? StringUtil.join(scopes, " ") : "");
        settings.setSettingChanged(TOKENS);
    }

    /**
     * Remove an additional account, including all channels assigned to it.
     *
     * @param username The account name
     */
    public synchronized void removeAccount(String username) {
        username = normalizeName(username);
        if (username == null) {
            return;
        }
        for (String channel : getChannels(username)) {
            settings.mapRemove(CHANNEL_ACCOUNTS, channel);
        }
        settings.mapRemove(TOKENS, username);
        settings.mapRemove(USER_IDS, username);
        settings.mapRemove(SCOPES, username);
        settings.setSettingChanged(TOKENS);
    }

    /**
     * The additional account the given channel should be joined with.
     *
     * @param channel The channel (with or without leading #)
     * @return The account name, or null if the main account should be used
     * (including if the assigned account doesn't exist anymore)
     */
    public synchronized String getChannelAccount(String channel) {
        channel = Helper.toValidChannel(channel);
        if (channel == null) {
            return null;
        }
        Object account = settings.mapGet(CHANNEL_ACCOUNTS, channel);
        if (account instanceof String && hasAccount((String) account)) {
            return (String) account;
        }
        return null;
    }

    /**
     * Set which account the given channel should be joined with.
     *
     * @param channel The channel (with or without leading #)
     * @param username The name of an additional account, or null/empty to use
     * the main account
     */
    public synchronized void setChannelAccount(String channel, String username) {
        channel = Helper.toValidChannel(channel);
        if (channel == null) {
            return;
        }
        username = normalizeName(username);
        if (username == null || !hasAccount(username)) {
            settings.mapRemove(CHANNEL_ACCOUNTS, channel);
        }
        else {
            settings.mapPut(CHANNEL_ACCOUNTS, channel, username);
        }
        settings.setSettingChanged(CHANNEL_ACCOUNTS);
    }

    /**
     * The channels assigned to the given additional account.
     *
     * @param username The account name
     * @return A new Set, may be empty but never null
     */
    public synchronized Set<String> getChannels(String username) {
        username = normalizeName(username);
        Set<String> result = new TreeSet<>();
        if (username == null) {
            return result;
        }
        for (Map.Entry<?, ?> entry : getMap(CHANNEL_ACCOUNTS).entrySet()) {
            if (username.equals(entry.getValue())) {
                result.add((String) entry.getKey());
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getMap(String settingName) {
        return settings.getMap(settingName);
    }

    private static String normalizeName(String username) {
        if (username == null) {
            return null;
        }
        username = StringUtil.toLowerCase(username.trim());
        if (username.startsWith("#")) {
            username = username.substring(1);
        }
        return username.isEmpty() ? null : username;
    }

    private static Set<String> parseScopes(String scopes) {
        Set<String> result = new HashSet<>();
        for (String scope : scopes.split(" ")) {
            if (!scope.isEmpty()) {
                result.add(scope);
            }
        }
        return result;
    }

}
