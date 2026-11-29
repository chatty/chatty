
package chatty.gui.components.routing;

import chatty.lang.Language;
import chatty.util.MiscUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

/**
 *
 * Custom Tab:
 * openOnMessage
 * openOnStart
 * channelLogo
 * exclusive
 * log
 * clear message on close
 * id (automatically title, unless chosen otherwise)
 * title? (saved upper/lowercase for reopening later, otherwise derive from id)
 * strip out custom colors/highlight?
 * 
 * When using "to:" in other place, it will automatically create an entry with
 * default settings if not yet exists.
 * 
 * Routing:
 * matcher
 * target dropdown
 * move/copy
 * 
 * 
 * bans/timeouts in custom tab?
 * 
 * 
 * @author tduva
 */
public class RoutingTargetSettings {
    
    private static Logger LOGGER = Logger.getLogger(RoutingTargetSettings.class.getName());
    
    private static final Map<Long, String> openOnMessageValues = new HashMap<>();
    
    static {
        openOnMessageValues.put(0L, "Don't open on message");
        openOnMessageValues.put(1L, "Open on any message");
        openOnMessageValues.put(2L, "Open on regular chat message");
        openOnMessageValues.put(3L, "Open on info message");
    }
    
    public static final int CHANNEL_LOGO_DEFAULT = 22;
    public static final int SHOW_CHANNEL_NAME_DEFAULT = 0;
    
    private final String targetName;
    public final int openOnMessage;
    public final boolean exclusive;
    private final String id;
    public final boolean logEnabled;
    private final String logFilename;
    public final int multiChannel;
    public final boolean channelFixed;
    public final boolean showAll;
    public final int channelLogo;
    public final int showChannelName;
    
    public RoutingTargetSettings(String targetName, int openOnMessage,
            boolean exlusive, boolean logEnabled, String logFilename,
            int multiChannel, boolean channelFixed, boolean showAll,
            int channelLogo, int showChannelName) {
        this.targetName = targetName;
        this.openOnMessage = openOnMessage;
        this.exclusive = exlusive;
        this.id = RoutingManager.toId(targetName);
        this.logEnabled = logEnabled;
        this.logFilename = logFilename;
        this.multiChannel = multiChannel;
        this.channelFixed = channelFixed;
        this.showAll = showAll;
        this.channelLogo = channelLogo;
        this.showChannelName = showChannelName;
    }
    
    public String getName() {
        return targetName;
    }
    
    public String getId() {
        return id;
    }
    
    public boolean shouldLog() {
        return logEnabled && logFilename != null && !logFilename.isEmpty();
    }
    
    /**
     * The part of the name chosen by the user.
     * 
     * @return 
     */
    public String getRawLogFilename() {
        return logFilename;
    }
    
    /**
     * The filename including the prefix. May also be used as directory name.
     * The ".log" suffix for chat log files (not directories) will get added
     * when actually writing the file.
     *
     * @return
     */
    public String getPrefixedLogFilename() {
        return shouldLog() ? "customTab-"+logFilename : null;
    }
    
    /**
     * The filename including the prefix and suffix added when writing the file.
     * Used for display only.
     *
     * @return
     */
    public String getFullLogFilename() {
        return shouldLog() ? "customTab-"+logFilename+".log" : null;
    }
    
    public String makeSettingsInfo() {
        String info = getOpenOnMessageLabel((long) openOnMessage);
        if (multiChannel == 1) {
            info += Language.getString("settings.routing.info.byChannel");
        }
        else if (multiChannel == 2) {
            info += Language.getString("settings.routing.info.byChannelAll");
        }
        return info;
    }
    
    /**
     * Creates a new RoutingTargetSettings object with the changed value.
     * 
     * @param newValue
     * @return 
     */
    public RoutingTargetSettings setChannelFixed(boolean newValue) {
        if (channelFixed == newValue) {
            return this;
        }
        return new RoutingTargetSettings(targetName, openOnMessage, exclusive, logEnabled, logFilename, multiChannel, newValue, showAll, channelLogo, showChannelName);
    }
    
    public RoutingTargetSettings setShowAll(boolean newValue) {
        if (showAll == newValue) {
            return this;
        }
        return new RoutingTargetSettings(targetName, openOnMessage, exclusive, logEnabled, logFilename, multiChannel, channelFixed, newValue, channelLogo, showChannelName);
    }
    
    public RoutingTargetSettings setChannelLogo(int newValue) {
        if (channelLogo == newValue) {
            return this;
        }
        return new RoutingTargetSettings(targetName, openOnMessage, exclusive, logEnabled, logFilename, multiChannel, channelFixed, showAll, newValue, showChannelName);
    }
    
    public RoutingTargetSettings setShowChannelName(int newValue) {
        if (showChannelName == newValue) {
            return this;
        }
        return new RoutingTargetSettings(targetName, openOnMessage, exclusive, logEnabled, logFilename, multiChannel, channelFixed, showAll, channelLogo, newValue);
    }
    
    public List toList() {
        List<Object> result = new ArrayList<>();
        result.add(targetName);
        result.add(openOnMessage);
        result.add(exclusive ? 1 : 0);
        result.add(logEnabled ? 1 : 0);
        result.add(logFilename);
        result.add(multiChannel);
        result.add(channelFixed ? 1 : 0);
        result.add(showAll ? 1 : 0);
        result.add(channelLogo);
        result.add(showChannelName);
        return result;
    }
    
    public static RoutingTargetSettings fromList(List list) {
        try {
            String name = (String) list.get(0);
            int openOnMessage = ((Number) list.get(1)).intValue();
            boolean exclusive = MiscUtil.isNumTrue(list.get(2));
            boolean logEnabled = false;
            String logFile = "";
            int multiChannel = 0;
            boolean channelFixed = false;
            boolean showAll = false;
            int channelLogo = CHANNEL_LOGO_DEFAULT;
            int showChannelName = SHOW_CHANNEL_NAME_DEFAULT;
            if (list.size() > 3) {
                logEnabled = MiscUtil.isNumTrue(list.get(3));
                logFile = (String) list.get(4);
                multiChannel = ((Number) list.get(5)).intValue();
                channelFixed = MiscUtil.isNumTrue(list.get(6));
                showAll = MiscUtil.isNumTrue(list.get(7));
            }
            if (list.size() > 8) {
                channelLogo = ((Number) list.get(8)).intValue();
            }
            if (list.size() > 9) {
                showChannelName = ((Number) list.get(9)).intValue();
            }
            return new RoutingTargetSettings(name, openOnMessage, exclusive, logEnabled, logFile, multiChannel, channelFixed, showAll, channelLogo, showChannelName);
        }
        catch (Exception ex) {
            LOGGER.warning("Error parsing routing entry: "+ex);
        }
        return null;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final RoutingTargetSettings other = (RoutingTargetSettings) obj;
        return Objects.equals(this.id, other.id);
    }
    
    @Override
    public int hashCode() {
        int hash = 7;
        hash = 37 * hash + Objects.hashCode(this.id);
        return hash;
    }
    
    public static Map<Long, String> getOpenOnMessageValues() {
        Map<Long, String> result = new HashMap<>();
        for (Long key : openOnMessageValues.keySet()) {
            result.put(key, getOpenOnMessageLabel(key));
        }
        return result;
    }

    private static String getOpenOnMessageLabel(long value) {
        String label = Language.getStringNull("settings.routing.openOnMessage."+value);
        return label != null ? label : openOnMessageValues.get(value);
    }
    
}
