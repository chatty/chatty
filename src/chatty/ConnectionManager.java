
package chatty;

import chatty.ChannelStateManager.ChannelStateListener;
import chatty.TwitchConnection.ConnectionListener;
import chatty.TwitchConnection.JoinError;
import chatty.lang.Language;
import chatty.util.BotNameManager;
import chatty.util.irc.MsgTags;
import chatty.util.settings.Settings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Manages the chat connection of the main account and the connections of
 * additional accounts (see {@link AccountManager}).
 *
 * <p>
 * Each channel is joined by exactly one connection: the main connection, or
 * the connection of the additional account assigned to the channel. Methods
 * taking a channel are routed to the connection the channel is open on, so
 * this mostly provides the same interface as {@link TwitchConnection}.
 *
 * <p>
 * Connections of additional accounts are created and connected when a channel
 * assigned to them is joined, and disconnected when no channel is open on them
 * anymore.
 */
public class ConnectionManager {

    private static final Logger LOGGER = Logger.getLogger(ConnectionManager.class.getName());

    private final ConnectionListener listener;
    private final Settings settings;
    private final RoomManager rooms;
    private final AccountManager accounts;
    private final TwitchConnection main;

    /**
     * Connections of additional accounts by account name, also used as lock
     * for the other fields used to manage these connections.
     */
    private final Map<String, TwitchConnection> alts = new HashMap<>();

    /**
     * Channels to join once the connection of the account (key) is
     * registered.
     */
    private final Map<String, Set<String>> pendingJoins = new HashMap<>();

    /**
     * Channels being moved to another connection, with the target account
     * (empty String for the main account).
     */
    private final Map<String, String> moving = new HashMap<>();

    //--------------------------
    // Applied to all connections
    //--------------------------
    private User.UserSettings userSettings;
    private CustomNames customNames;
    private BotNameManager botNameManager;
    private final List<ChannelStateListener> channelStateListeners = new ArrayList<>();
    private Long maxReconnectionAttempts;
    private String spamProtection;

    private volatile String server;
    private volatile String ports;

    public ConnectionManager(ConnectionListener listener, Settings settings,
            RoomManager rooms, AccountManager accounts) {
        this.listener = listener;
        this.settings = settings;
        this.rooms = rooms;
        this.accounts = accounts;
        ManagedListener mainListener = new ManagedListener(null);
        this.main = new TwitchConnection(mainListener, settings, "main", rooms);
        mainListener.conn = main;
    }

    /**
     * The connection of the main account.
     *
     * @return
     */
    public TwitchConnection getMain() {
        return main;
    }

    //==========================
    // Routing
    //==========================

    /**
     * The connection the channel is currently open on, or the main connection
     * if it isn't open on the connection of any additional account.
     *
     * @param channel The channel
     * @return The connection, never null
     */
    private TwitchConnection get(String channel) {
        TwitchConnection result = getOpen(channel);
        return result != null ? result : main;
    }

    /**
     * The connection the channel is currently open on.
     *
     * @param channel The channel
     * @return The connection, or null if not open on any connection
     */
    private TwitchConnection getOpen(String channel) {
        if (channel == null) {
            return null;
        }
        synchronized (alts) {
            for (TwitchConnection c : alts.values()) {
                if (c.isChannelOpen(channel)) {
                    return c;
                }
            }
        }
        if (main.isChannelOpen(channel)) {
            return main;
        }
        return null;
    }

    private List<TwitchConnection> getAll() {
        List<TwitchConnection> result = new ArrayList<>();
        result.add(main);
        synchronized (alts) {
            result.addAll(alts.values());
        }
        return result;
    }

    /**
     * Get the connection of the given additional account, creating it if
     * necessary.
     *
     * @param account The account name, or null for the main account
     * @return The connection
     */
    private TwitchConnection getConnection(String account) {
        if (account == null) {
            return main;
        }
        synchronized (alts) {
            TwitchConnection c = alts.get(account);
            if (c == null) {
                ManagedListener altListener = new ManagedListener(account);
                c = new TwitchConnection(altListener, settings, "acc-"+account, rooms);
                altListener.conn = c;
                if (userSettings != null) {
                    c.setUserSettings(userSettings);
                }
                if (customNames != null) {
                    c.setCustomNamesManager(customNames);
                }
                if (botNameManager != null) {
                    c.setBotNameManager(botNameManager);
                }
                for (ChannelStateListener l : channelStateListeners) {
                    c.addChannelStateListener(l);
                }
                if (maxReconnectionAttempts != null) {
                    c.setMaxReconnectionAttempts(maxReconnectionAttempts);
                }
                if (spamProtection != null) {
                    c.setSpamProtection(spamProtection);
                }
                alts.put(account, c);
            }
            return c;
        }
    }

    /**
     * The name of the additional account the channel is currently open on.
     *
     * @param channel The channel
     * @return The account name, or null if the channel is not open on the
     * connection of an additional account
     */
    public String getAccount(String channel) {
        if (channel == null) {
            return null;
        }
        synchronized (alts) {
            for (Map.Entry<String, TwitchConnection> entry : alts.entrySet()) {
                if (entry.getValue().isChannelOpen(channel)) {
                    return entry.getKey();
                }
            }
            for (Map.Entry<String, Set<String>> entry : pendingJoins.entrySet()) {
                if (entry.getValue().contains(channel)) {
                    // Empty key is the main account
                    return entry.getKey().isEmpty() ? null : entry.getKey();
                }
            }
        }
        return null;
    }

    /**
     * The name of the account the channel is joined with (or would be if it
     * is not open yet).
     *
     * @param channel The channel
     * @return The account name, never null
     */
    public String getUsername(String channel) {
        String account = getAccount(channel);
        if (account != null) {
            return account;
        }
        if (getOpen(channel) == null) {
            account = accounts.getChannelAccount(channel);
            if (account != null) {
                return account;
            }
        }
        return main.getUsername();
    }

    //==========================
    // Joining / Connecting
    //==========================

    public void connect(String server, String ports, String username,
            String password, String[] autojoin) {
        this.server = server;
        this.ports = ports;
        List<String> mainChannels = new ArrayList<>();
        Map<String, Set<String>> accountChannels = new LinkedHashMap<>();
        for (String channel : autojoin) {
            String account = accounts.getChannelAccount(channel);
            if (account == null) {
                mainChannels.add(channel);
            }
            else {
                accountChannels.computeIfAbsent(account, k -> new LinkedHashSet<>()).add(Helper.toValidChannel(channel));
            }
        }
        main.connect(server, ports, username, password, mainChannels.toArray(new String[0]));
        for (Map.Entry<String, Set<String>> entry : accountChannels.entrySet()) {
            join(entry.getKey(), entry.getValue(), true);
        }
    }

    public void joinChannel(String channel) {
        Set<String> channels = new HashSet<>();
        channels.add(channel);
        joinChannels(channels);
    }

    /**
     * Join the given channels, each with the account assigned to it.
     *
     * @param channels The channels (may contain invalid names)
     */
    public void joinChannels(Set<String> channels) {
        Set<String> mainChannels = new LinkedHashSet<>();
        Map<String, Set<String>> accountChannels = new LinkedHashMap<>();
        for (String channel : channels) {
            String valid = Helper.toValidChannel(channel);
            String account = valid != null ? accounts.getChannelAccount(valid) : null;
            if (account == null) {
                TwitchConnection open = getOpen(valid);
                if (open != null && open != main) {
                    // Assigned to main, but open on another connection
                    move(valid, open, null);
                }
                else {
                    // Also invalid names, so the main connection outputs errors
                    mainChannels.add(channel);
                }
            }
            else {
                accountChannels.computeIfAbsent(account, k -> new LinkedHashSet<>()).add(valid);
            }
        }
        if (!mainChannels.isEmpty()) {
            main.joinChannels(mainChannels);
        }
        for (Map.Entry<String, Set<String>> entry : accountChannels.entrySet()) {
            join(entry.getKey(), entry.getValue(), true);
        }
    }

    /**
     * Join channels with the connection of an additional account, connecting
     * it if necessary.
     *
     * @param account The account name (not null)
     * @param channels Valid channel names
     * @param explicit Whether the user requested to join (as opposed to the
     * channel being moved), which outputs an error if already joined
     */
    private void join(String account, Set<String> channels, boolean explicit) {
        if (!accounts.hasAccount(account)) {
            for (String channel : channels) {
                info(channel, Language.getString("accounts.notFound", account));
            }
            return;
        }
        TwitchConnection target = getConnection(account);
        Set<String> toJoin = new LinkedHashSet<>();
        for (String channel : channels) {
            TwitchConnection open = getOpen(channel);
            if (open != null && open != target) {
                move(channel, open, account);
            }
            else if (open == target && target.isRegistered() && target.onChannel(channel)) {
                if (explicit) {
                    listener.onJoinError(channels, channel, JoinError.ALREADY_JOINED);
                }
            }
            else {
                toJoin.add(channel);
            }
        }
        if (toJoin.isEmpty()) {
            return;
        }
        if (target.isRegistered()) {
            target.joinChannels(toJoin);
        }
        else {
            boolean connect;
            synchronized (alts) {
                pendingJoins.computeIfAbsent(account, k -> new LinkedHashSet<>()).addAll(toJoin);
                connect = target.isOffline();
            }
            // Open tabs already, so the user can see what's going on
            listener.onJoinScheduled(toJoin);
            if (connect) {
                connectAccount(account, target);
            }
        }
    }

    private void connectAccount(String account, TwitchConnection c) {
        AccountManager.Account accountData = accounts.getAccount(account);
        if (accountData == null) {
            return;
        }
        String server = this.server;
        String ports = this.ports;
        if (server == null || server.isEmpty()) {
            server = settings.getString("serverDefault");
        }
        if (ports == null || ports.isEmpty()) {
            ports = settings.getString("portDefault");
        }
        LOGGER.info("Connecting additional account "+account);
        c.connect(server, ports, accountData.username, "oauth:"+accountData.token, new String[0]);
    }

    /**
     * Join channels that were waiting for the connection to be registered.
     *
     * @param account
     * @param c
     */
    private void joinPending(String account, TwitchConnection c) {
        Set<String> pending;
        synchronized (alts) {
            pending = pendingJoins.remove(account);
        }
        if (pending != null && !pending.isEmpty()) {
            c.joinChannels(pending);
        }
    }

    private Set<String> getPending(String account) {
        synchronized (alts) {
            Set<String> pending = pendingJoins.get(account);
            return pending != null ? new HashSet<>(pending) : new HashSet<>();
        }
    }

    /**
     * Change the account a channel is joined with. If the channel is
     * currently open, it is moved to the connection of that account.
     *
     * @param channel The channel
     * @param account The name of an additional account, or null for the main
     * account
     */
    public void setChannelAccount(String channel, String account) {
        String valid = Helper.toValidChannel(channel);
        if (valid == null) {
            return;
        }
        accounts.setChannelAccount(valid, account);
        if (isChannelOpen(valid)) {
            String target = accounts.getChannelAccount(valid);
            if (target == null) {
                TwitchConnection open = getOpen(valid);
                if (open != null && open != main) {
                    move(valid, open, null);
                }
            }
            else {
                join(target, Collections.singleton(valid), false);
            }
        }
    }

    /**
     * Move an open channel to the connection of another account, by leaving
     * it on the current connection (without closing the channel) and then
     * joining it with the other connection.
     *
     * @param channel The channel
     * @param from The connection the channel is currently open on
     * @param toAccount The account to join with, null for the main account
     */
    private void move(String channel, TwitchConnection from, String toAccount) {
        synchronized (alts) {
            moving.put(channel, toAccount == null ? "" : toAccount);
        }
        info(channel, Language.getString("accounts.switching",
                toAccount == null ? main.getUsername() : toAccount));
        if (from.onChannel(channel)) {
            // Continues when the channel has been left
            from.partChannel(channel);
        }
        else {
            finishMove(channel, from);
        }
    }

    private boolean isMoving(String channel) {
        synchronized (alts) {
            return moving.containsKey(channel);
        }
    }

    private void finishMove(String channel, TwitchConnection from) {
        String toAccount;
        synchronized (alts) {
            toAccount = moving.remove(channel);
        }
        if (toAccount == null) {
            return;
        }
        from.closeChannel(channel);
        listener.onUserlistCleared(channel);
        disconnectIfUnused(from);
        if (toAccount.isEmpty()) {
            if (main.isRegistered()) {
                main.joinChannel(channel);
            }
            else {
                // Wait for the main connection (key "" for main account)
                synchronized (alts) {
                    pendingJoins.computeIfAbsent("", k -> new LinkedHashSet<>()).add(channel);
                }
                info(channel, Language.getString("accounts.joinWhenConnected"));
            }
        }
        else {
            join(toAccount, Collections.singleton(channel), false);
        }
    }

    /**
     * Disconnect the connection of an additional account if no channel is
     * open or waiting to be joined on it.
     *
     * @param c The connection
     */
    private void disconnectIfUnused(TwitchConnection c) {
        if (c == main || c.isOffline()) {
            return;
        }
        String unusedAccount = null;
        synchronized (alts) {
            for (Map.Entry<String, TwitchConnection> entry : alts.entrySet()) {
                if (entry.getValue() == c) {
                    Set<String> pending = pendingJoins.get(entry.getKey());
                    if (c.getOpenChannels().isEmpty()
                            && (pending == null || pending.isEmpty())
                            && !moving.containsValue(entry.getKey())) {
                        unusedAccount = entry.getKey();
                    }
                    break;
                }
            }
        }
        // Not while holding the lock, since it may cause events
        if (unusedAccount != null) {
            LOGGER.info("Disconnecting unused additional account "+unusedAccount);
            c.disconnect();
        }
    }

    /**
     * Called when an additional account was removed, to move its channels to
     * the main connection.
     *
     * @param account The account name
     */
    public void accountRemoved(String account) {
        TwitchConnection c;
        synchronized (alts) {
            c = alts.get(account);
            pendingJoins.remove(account);
        }
        if (c != null) {
            for (String channel : c.getOpenChannels()) {
                move(channel, c, null);
            }
        }
    }

    //==========================
    // Channel specific
    //==========================

    public User getUser(String channel, String name) {
        return get(channel).getUser(channel, name);
    }

    public User getExistingUser(String channel, String name) {
        return get(channel).getExistingUser(channel, name);
    }

    public int clearLines(String channel, boolean numberOfMessagesOnly) {
        return get(channel).clearLines(channel, numberOfMessagesOnly);
    }

    public boolean isUserlistLoaded(String channel) {
        return get(channel).isUserlistLoaded(channel);
    }

    public boolean onChannel(String channel) {
        return get(channel).onChannel(channel);
    }

    public boolean onChannel(String channel, boolean showMessage) {
        return get(channel).onChannel(channel, showMessage);
    }

    public boolean isChannelOpen(String channel) {
        return getOpen(channel) != null;
    }

    public void rejoinChannel(String channel) {
        get(channel).rejoinChannel(channel);
    }

    public void partChannel(String channel) {
        get(channel).partChannel(channel);
    }

    public void closeChannel(String channel) {
        TwitchConnection c = get(channel);
        c.closeChannel(channel);
        List<TwitchConnection> altConnections;
        synchronized (alts) {
            for (Set<String> pending : pendingJoins.values()) {
                pending.remove(channel);
            }
            moving.remove(channel);
            altConnections = new ArrayList<>(alts.values());
        }
        // A pending channel may have been the only one of a connection
        for (TwitchConnection alt : altConnections) {
            disconnectIfUnused(alt);
        }
    }

    public User localUserJoined(String channel) {
        return get(channel).localUserJoined(channel);
    }

    public User getLocalUser(String channel) {
        return get(channel).getLocalUser(channel);
    }

    public User userJoined(String channel, String name) {
        return get(channel).userJoined(channel, name);
    }

    public boolean command(String channel, String command, String parameters,
            String msgId) {
        return get(channel).command(channel, command, parameters, msgId);
    }

    public void sendCommandMessage(String channel, String message, String echo) {
        get(channel).sendCommandMessage(channel, message, echo);
    }

    public boolean sendSpamProtectedMessage(String channel, String message, boolean action) {
        return get(channel).sendSpamProtectedMessage(channel, message, action);
    }

    public boolean sendSpamProtectedMessage(String channel, String message,
            boolean action, MsgTags tags) {
        return get(channel).sendSpamProtectedMessage(channel, message, action, tags);
    }

    public ChannelState getChannelState(String channel) {
        return get(channel).getChannelState(channel);
    }

    public boolean onOwnerChannel(String ownerChannel) {
        for (TwitchConnection c : getAll()) {
            if (c.onOwnerChannel(ownerChannel)) {
                return true;
            }
        }
        return false;
    }

    public void updateRoom(Room room) {
        for (TwitchConnection c : getAll()) {
            c.updateRoom(room);
        }
    }

    private void info(String channel, String message) {
        listener.onInfo(rooms.getRoom(channel), message, MsgTags.EMPTY);
    }

    //==========================
    // All channels
    //==========================

    public Set<String> getOpenChannels() {
        Set<String> result = new HashSet<>();
        for (TwitchConnection c : getAll()) {
            result.addAll(c.getOpenChannels());
        }
        return result;
    }

    public Set<Room> getOpenRooms() {
        Set<Room> result = new HashSet<>();
        for (TwitchConnection c : getAll()) {
            result.addAll(c.getOpenRooms());
        }
        return result;
    }

    public void setAllOffline() {
        for (TwitchConnection c : getAll()) {
            c.setAllOffline();
        }
    }

    //==========================
    // Main connection / Global
    //==========================

    /**
     * The name of the main account.
     *
     * @return
     */
    public String getUsername() {
        return main.getUsername();
    }

    public Room getRoomByChannel(String channel) {
        return main.getRoomByChannel(channel);
    }

    public int getState() {
        return main.getState();
    }

    public boolean isOffline() {
        return main.isOffline();
    }

    public boolean isRegistered() {
        return main.isRegistered();
    }

    public void setLogin(String username, String password) {
        main.setLogin(username, password);
    }

    public User getSpecialUser() {
        return main.getSpecialUser();
    }

    public void sendRaw(String text) {
        main.sendRaw(text);
    }

    public void simulate(String data) {
        main.simulate(data);
    }

    public void addNewCommands(Commands commands, TwitchClient client) {
        main.addNewCommands(commands, client);
    }

    /**
     * Reconnect the main connection and the connections of additional
     * accounts that have open channels.
     */
    public void reconnect() {
        main.reconnect();
        List<TwitchConnection> altConnections;
        synchronized (alts) {
            altConnections = new ArrayList<>(alts.values());
        }
        for (TwitchConnection c : altConnections) {
            if (!c.getOpenChannels().isEmpty() && c.isOffline()) {
                c.reconnect();
            }
        }
    }

    /**
     * Disconnect all connections.
     *
     * @return Whether the main connection was disconnected
     */
    public boolean disconnect() {
        boolean result = main.disconnect();
        List<TwitchConnection> altConnections;
        synchronized (alts) {
            pendingJoins.clear();
            altConnections = new ArrayList<>(alts.values());
        }
        for (TwitchConnection c : altConnections) {
            c.disconnect();
        }
        return result;
    }

    public void quit() {
        for (TwitchConnection c : getAll()) {
            c.quit();
        }
    }

    public String getConnectionInfo() {
        StringBuilder b = new StringBuilder(main.getConnectionInfo());
        synchronized (alts) {
            for (Map.Entry<String, TwitchConnection> entry : alts.entrySet()) {
                if (!entry.getValue().isOffline()) {
                    b.append(" [").append(entry.getKey()).append("] ");
                    b.append(entry.getValue().getConnectionInfo());
                }
            }
        }
        return b.toString();
    }

    public void debugConnection() {
        for (TwitchConnection c : getAll()) {
            c.debugConnection();
        }
    }

    //--------------------------
    // Settings for all connections
    //--------------------------

    public void setUserSettings(User.UserSettings userSettings) {
        synchronized (alts) {
            this.userSettings = userSettings;
        }
        for (TwitchConnection c : getAll()) {
            c.setUserSettings(userSettings);
        }
    }

    public void setCustomNamesManager(CustomNames customNames) {
        synchronized (alts) {
            this.customNames = customNames;
        }
        for (TwitchConnection c : getAll()) {
            c.setCustomNamesManager(customNames);
        }
    }

    public void setBotNameManager(BotNameManager botNameManager) {
        synchronized (alts) {
            this.botNameManager = botNameManager;
        }
        for (TwitchConnection c : getAll()) {
            c.setBotNameManager(botNameManager);
        }
    }

    public void addChannelStateListener(ChannelStateListener listener) {
        synchronized (alts) {
            channelStateListeners.add(listener);
        }
        for (TwitchConnection c : getAll()) {
            c.addChannelStateListener(listener);
        }
    }

    public void setMaxReconnectionAttempts(long num) {
        synchronized (alts) {
            this.maxReconnectionAttempts = num;
        }
        for (TwitchConnection c : getAll()) {
            c.setMaxReconnectionAttempts(num);
        }
    }

    public void setSpamProtection(String setting) {
        synchronized (alts) {
            this.spamProtection = setting;
        }
        for (TwitchConnection c : getAll()) {
            c.setSpamProtection(setting);
        }
    }

    //==========================
    // Listener
    //==========================

    /**
     * Forwards events of a connection to the main listener. Events of
     * connections of additional accounts that are not channel specific are
     * output to the channels of that connection instead.
     */
    private class ManagedListener implements ConnectionListener {

        /**
         * The account name, null for the main connection.
         */
        private final String account;

        private TwitchConnection conn;

        ManagedListener(String account) {
            this.account = account;
        }

        private boolean isMain() {
            return account == null;
        }

        /**
         * Output an info message to all channels of this connection.
         *
         * @param message
         */
        private void infoAll(String message) {
            Set<String> channels = conn.getOpenChannels();
            channels.addAll(getPending(account));
            for (String channel : channels) {
                listener.onInfo(rooms.getRoom(channel), "["+account+"] "+message, MsgTags.EMPTY);
            }
        }

        @Override
        public void onJoinScheduled(Collection<String> channels) {
            listener.onJoinScheduled(channels);
        }

        @Override
        public void onJoinAttempt(Room room) {
            listener.onJoinAttempt(room);
        }

        @Override
        public void onChannelJoined(User user) {
            listener.onChannelJoined(user);
        }

        @Override
        public void onChannelLeft(Room room, boolean closeChannel) {
            if (isMoving(room.getChannel())) {
                listener.onChannelLeft(room, false);
                finishMove(room.getChannel(), conn);
            }
            else {
                listener.onChannelLeft(room, closeChannel);
            }
        }

        @Override
        public void onJoin(User user) {
            listener.onJoin(user);
        }

        @Override
        public void onPart(User user) {
            listener.onPart(user);
        }

        @Override
        public void onUserAdded(User user) {
            listener.onUserAdded(user);
        }

        @Override
        public void onUserRemoved(User user) {
            listener.onUserRemoved(user);
        }

        @Override
        public void onUserlistCleared(String channel) {
            listener.onUserlistCleared(channel);
        }

        @Override
        public void onUserUpdated(User user) {
            listener.onUserUpdated(user);
        }

        @Override
        public void onChannelMessage(User user, String msg, boolean action, MsgTags tags) {
            listener.onChannelMessage(user, msg, action, tags);
        }

        @Override
        public void onWhisper(User user, String message, String emotes) {
            if (isMain()) {
                listener.onWhisper(user, message, emotes);
            }
        }

        @Override
        public void onNotice(String message) {
            if (isMain()) {
                listener.onNotice(message);
            }
            else {
                infoAll(message);
            }
        }

        @Override
        public void onInfo(Room room, String infoMessage, MsgTags tags) {
            listener.onInfo(room, infoMessage, tags);
        }

        @Override
        public void onInfo(String infoMessage) {
            if (isMain()) {
                listener.onInfo(infoMessage);
            }
            else {
                listener.onInfo("["+account+"] "+infoMessage);
            }
        }

        @Override
        public void onGlobalInfo(String message) {
            if (isMain()) {
                listener.onGlobalInfo(message);
            }
            else {
                infoAll(message);
            }
        }

        @Override
        public void onBan(User user, long length, String reason, String targetMsgId) {
            listener.onBan(user, length, reason, targetMsgId);
        }

        @Override
        public void onMsgDeleted(User user, String targetMsgId, String msg) {
            listener.onMsgDeleted(user, targetMsgId, msg);
        }

        @Override
        public void onRegistered() {
            if (isMain()) {
                listener.onRegistered();
                joinPending("", conn);
            }
            else {
                joinPending(account, conn);
            }
        }

        @Override
        public void onDisconnect(int reason, String reasonMessage) {
            if (isMain()) {
                listener.onDisconnect(reason, reasonMessage);
            }
            else if (reason == Irc.ERROR_REGISTRATION_FAILED) {
                infoAll(Language.getString("accounts.loginFailed", account));
            }
        }

        @Override
        public void onMod(User user) {
            listener.onMod(user);
        }

        @Override
        public void onUnmod(User user) {
            listener.onUnmod(user);
        }

        @Override
        public void onConnectionStateChanged(int state) {
            listener.onConnectionStateChanged(state);
        }

        @Override
        public void onConnectionPrepare(String server) {
            if (isMain()) {
                listener.onConnectionPrepare(server);
            }
            else {
                infoAll(Language.getString("chat.connecting2")+" "+server+"..");
            }
        }

        @Override
        public void onConnectAttempt(String server, int port, boolean secured) {
            if (isMain()) {
                listener.onConnectAttempt(server, port, secured);
            }
        }

        @Override
        public void onEmotesets(String channel, Set<String> emotesets) {
            // Emotesets are only used for the main account for now
            if (isMain()) {
                listener.onEmotesets(channel, emotesets);
            }
        }

        @Override
        public void onConnectError(String message) {
            if (isMain()) {
                listener.onConnectError(message);
            }
            else {
                infoAll(message);
            }
        }

        @Override
        public void onJoinError(Set<String> toJoin, String errorChannel, JoinError error) {
            if (!isMain() && error == JoinError.NOT_REGISTERED) {
                // Join once connected
                Set<String> channels = new LinkedHashSet<>();
                for (String channel : toJoin) {
                    String valid = Helper.toValidChannel(channel);
                    if (valid != null) {
                        channels.add(valid);
                    }
                }
                join(account, channels, false);
            }
            else {
                listener.onJoinError(toJoin, errorChannel, error);
            }
        }

        @Override
        public void onRawReceived(String text) {
            listener.onRawReceived(text);
        }

        @Override
        public void onRawSent(String text) {
            listener.onRawSent(text);
        }

        @Override
        public void onChannelCleared(Room room) {
            listener.onChannelCleared(room);
        }

        @Override
        public void onSubscriberNotification(User user, String text, String message, int months, MsgTags tags) {
            listener.onSubscriberNotification(user, text, message, months, tags);
        }

        @Override
        public void onUsernotice(String type, User user, String text, String message, MsgTags tags) {
            listener.onUsernotice(type, user, text, message, tags);
        }

        @Override
        public void onSpecialMessage(String name, String message) {
            listener.onSpecialMessage(name, message);
        }

        @Override
        public void onRoomId(String channel, String id) {
            listener.onRoomId(channel, id);
        }

    }

}
