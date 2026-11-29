
package chatty.gui.components.menus;

import chatty.gui.components.help.About;
import chatty.lang.Language;
import chatty.util.commands.Parameters;
import chatty.util.settings.Settings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.ImageIcon;

/**
 * Provides some useful functions for several different context menus.
 * 
 * @author tduva
 */
public class ContextMenuHelper {
    
    protected static final ImageIcon ICON_SPACING = new ImageIcon(ContextMenuHelper.class.getResource("transparent-10x1.png"));
    protected static final ImageIcon ICON_WEB = new ImageIcon(About.class.getResource("go-web.png"));
    protected static final ImageIcon ICON_IMAGE = new ImageIcon(ContextMenuHelper.class.getResource("image-icon.png"));
    protected static final ImageIcon ICON_COMMANDLINE = new ImageIcon(ContextMenuHelper.class.getResource("commandline.png"));
    protected static final ImageIcon ICON_COPY = new ImageIcon(ContextMenuHelper.class.getResource("edit-copy.png"));

    public static boolean enableLivestreamer = true;
    
    // This shouldn't usually be used before it is set, but just to be sure set
    // it to an empty String instead of null by default
    public static String livestreamerQualities = "";
    public static Settings settings;
    
    /**
     * Pattern for finding the qualities in the Livestreamer qualities setting
     */
    private static final Pattern LIVESTREAMER_PATTERN
            = Pattern.compile("(\\|)|(?:\\{(?<name>[^:}]+:)?(?<qualities>.+?)\\})|(?<basic>[^,\\s]+)");
    
    /**
     * Adds menu items to the given ContextMenu that provide ways to do stream
     * related stuff.
     * 
     * @param m The menu to add the items to
     * @param numStreams How many streams this is for (labels the menu items
     * accordingly)
     * @param parameters
     * @see addStreamsOptions(ContextMenu, int, boolean)
     */
    protected static void addStreamsOptions(ContextMenu m, int numStreams, Parameters parameters) {
        addStreamsOptions(m, numStreams, true, parameters);
    }
    
    /**
     * Adds menu items to the given ContextMenu that provide ways to do stream
     * related stuff.
     * 
     * @param m The menu to add the items to
     * @param numStreams How many streams this is for (labels the menu items
     * accordingly)
     * @param join Whether to add a join channel menu item
     * @param parameters
     */
    protected static void addStreamsOptions(ContextMenu m, int numStreams, boolean join, Parameters parameters) {
        String streamSubmenu = Language.getString("cm.twitchStream");
        String miscSubmenu = Language.getString("channelCm.menu.misc");
        m.setSubMenuIcon(streamSubmenu, ICON_SPACING);
        m.addItem("stream", Language.getString("cm.stream.normal"), streamSubmenu);
        m.addItem("streamPopout", Language.getString("cm.stream.popout"), streamSubmenu);
        m.addItem("streamChat", Language.getString("cm.stream.chat"), streamSubmenu);
        m.addSeparator(streamSubmenu);
        m.addItem("streamsMultitwitchtv", "Multitwitch.tv", streamSubmenu);
        m.addItem("streamsSpeedruntv", "Speedrun.tv", streamSubmenu);
        m.addItem("streamsKadgar", "Kadgar.net", streamSubmenu);
        addLivestreamerOptions(m);
        if (join) {
            m.addSeparator();
            m.addItem("join", Language.getString("channelCm.join", numStreams));
            m.addSeparator();
            m.addItem("raidchannel", Language.getString("channelCm.raidChannel"), miscSubmenu);
            m.addSeparator(miscSubmenu);
            m.addItem("copy", Language.getString("channelCm.copyStreamname"), miscSubmenu);
            m.addSeparator(miscSubmenu);
            m.addItem("favoriteChannel", Language.getString("channelCm.favorite"), miscSubmenu);
            m.addItem("unfavoriteChannel", Language.getString("channelCm.unfavorite"), miscSubmenu);
        }
        CommandMenuItems.addCommands(CommandMenuItems.MenuType.STREAMS, m, parameters);
    }
    
    /**
     * Parses the livestreamer qualities setting and adds the defined qualities
     * as menu items.
     * 
     * @param m 
     */
    public static void addLivestreamerOptions(ContextMenu m) {
        if (enableLivestreamer) {
            String livestreamerMenu = "Streamlink";
            m.setSubMenuIcon(livestreamerMenu, ICON_COMMANDLINE);
            List<Quality> qualities = parseLivestreamerQualities(livestreamerQualities);
            for (Quality q : qualities) {
                if (q == null) {
                    m.addSeparator(livestreamerMenu);
                } else {
                    m.addItem("livestreamerQ"+q.qualities, q.displayName, livestreamerMenu);
                }
            }
        }
    }

    static List<Quality> parseLivestreamerQualities(String input) {
        List<Quality> result = new ArrayList<>();
        Matcher matcher = LIVESTREAMER_PATTERN.matcher(input);
        boolean sep = false;
        while (matcher.find()) {
            if (matcher.group().equals("|")) {
                // Separator found, add before next quality
                sep = true;
            } else {
                // Quality found
                if (sep) {
                    result.add(null);
                }
                String match;
                String displayName;

                // Quality
                if (matcher.group("qualities") != null) {
                    // Advanced format { }
                    match = matcher.group("qualities");
                } else {
                    // Basic format
                    match = matcher.group();
                }

                // Display name
                if (matcher.group("name") != null) {
                    displayName = matcher.group("name").replace(":", "");
                } else {
                    displayName = match;
                }

                result.add(new Quality(displayName, match));
                sep = false;
            }
        }
        return result;
    }
    
    static class Quality {
        String displayName;
        String qualities;
        
        Quality(String displayName, String qualities) {
            this.displayName = displayName;
            this.qualities = qualities;
        }
        
        @Override
        public boolean equals(Object obj) {
            if (obj == null) {
                return false;
            }
            if (getClass() != obj.getClass()) {
                return false;
            }
            final Quality other = (Quality) obj;
            if (!Objects.equals(this.displayName, other.displayName)) {
                return false;
            }
            if (!Objects.equals(this.qualities, other.qualities)) {
                return false;
            }
            return true;
        }

        @Override
        public int hashCode() {
            int hash = 7;
            hash = 83 * hash + Objects.hashCode(this.displayName);
            hash = 83 * hash + Objects.hashCode(this.qualities);
            return hash;
        }
    }
    
    public static void addIgnore(ContextMenu m, String name, String submenu, boolean whisper) {
        if (settings != null) {
            String setting = whisper ? "ignoredUsersWhisper" : "ignoredUsers";
            String item = whisper ? "Whisper" : "";
            if (settings.listContains(setting, name)) {
                m.addItem("unignore"+item, Language.getString(whisper ? "userCm.unignoreWhisper" : "userCm.unignoreChat"), submenu);
            } else {
                m.addItem("ignore"+item, Language.getString(whisper ? "userCm.ignoreWhisper" : "userCm.ignoreChat"), submenu);
            }
        }
    }
    
    /**
     * Adds a submenu containing the provided options as radio menu items, which
     * the current value selected. If the current value is not one of the
     * options and additional option will be added.
     *
     * @param menu The ContextMenu to add to
     * @param submenu The name of the submenu
     * @param actionPrefix The menu action prefix, the numeric value will be
     * appended to this
     * @param currentValue The current value which will be selected
     * @param options Numeric value/menu item label pairs
     */
    public static void addNumericOptions(ContextMenu menu, String submenu, String actionPrefix, long currentValue, Map<Long, String> options) {
        if (!options.containsKey(currentValue)) {
            // Show current value raw if it's not a valid option, like a setting using a combo box would
            String action = actionPrefix+currentValue;
            menu.addRadioItem(action, String.valueOf(currentValue), submenu, submenu);
            menu.getItem(action).setSelected(true);
        }
        for (Map.Entry<Long, String> entry : options.entrySet()) {
            String action = actionPrefix+entry.getKey();
            menu.addRadioItem(action, entry.getValue(), submenu, submenu);
            if (entry.getKey() == currentValue) {
                menu.getItem(action).setSelected(true);
            }
        }
    }
    
    /**
     * Gets the numeric value from an action received from a menu item created
     * with {@link addNumericOptions(ContextMenu, String, String, long, Map)}.
     * It is safe to apply this function to every received action, not just ones
     * with the correct {@code actionPrefix}.
     * 
     * @param receivedAction The action received from the menu item
     * @param actionPrefix The same action prefix used when creating the menu
     * @param handler Function that receives the numeric value
     */
    public static void handleNumericOption(String receivedAction, String actionPrefix, Consumer<Long> handler) {
        if (receivedAction.startsWith(actionPrefix)) {
            long value = Long.parseLong(receivedAction.substring(actionPrefix.length()));
            handler.accept(value);
        }
    }
    
}
