
package chatty.gui.components.menus;

import chatty.Helper;
import chatty.gui.components.Channel;
import chatty.lang.Language;
import chatty.util.commands.Parameters;
import java.awt.event.ActionEvent;
import java.util.Collection;
import java.util.function.Supplier;


/**
 * The default Context Menu for the Channel
 * 
 * @author tduva
 */
public class ChannelContextMenu extends ContextMenu {
    
    private static final String MISC_MENU = Language.getString("channelCm.menu.misc");
    
    /**
     * Action command prefix for choosing the account a channel is joined with,
     * followed by the account name (empty for the main account).
     */
    public static final String ACCOUNT_PREFIX = "chatAccount:";
    
    /**
     * Provides the names of the additional accounts (set by the main GUI).
     */
    public static volatile Supplier<Collection<String>> accountNames;
    
    /**
     * Provides the name of the main account (set by the main GUI).
     */
    public static volatile Supplier<String> mainAccountName;
    
    private final ContextMenuListener listener;
    
    private final Channel channel;
    
    public ChannelContextMenu(ContextMenuListener listener, Channel channel) {
        this.listener = listener;
        this.channel = channel;
        
        Parameters parameters = Helper.createRoomParameters(channel.getRoom());
        
        addItem("channelInfo", Language.getString("menubar.dialog.channelInfo"));
        addItem("channelAdmin", Language.getString("menubar.dialog.channelAdmin"));
        addAccountItems();
        addSeparator();
        ContextMenuHelper.addStreamsOptions(this, 1, false, parameters);
        addSeparator();
        
        addItem("raidchannel", Language.getString("channelCm.raidChannel"), MISC_MENU);
        addSeparator(MISC_MENU);
        addItem("copy", Language.getString("channelCm.copyStreamname"), MISC_MENU);
        addSeparator(MISC_MENU);
        addItem("srcOpen", Language.getString("channelCm.speedruncom"), MISC_MENU);
        
        addSeparator();
        addItem("closeChannel", Language.getString("channelCm.closeChannel"));
        
        CommandMenuItems.addCommands(CommandMenuItems.MenuType.CHANNEL, this, parameters);
    }

    /**
     * Submenu to choose which account the channel is joined with.
     */
    private void addAccountItems() {
        if (!Helper.isRegularChannelStrict(channel.getChannel())) {
            return;
        }
        String menu = Language.getString("channelCm.menu.account");
        String current = channel.getAccount();
        String main = mainAccountName != null ? mainAccountName.get() : null;
        String mainLabel = Language.getString("channelCm.account.main");
        if (main != null && !main.isEmpty()) {
            mainLabel = main+" ("+mainLabel+")";
        }
        addCheckboxItem(ACCOUNT_PREFIX, mainLabel, menu, current == null);
        if (accountNames != null) {
            for (String name : accountNames.get()) {
                addCheckboxItem(ACCOUNT_PREFIX+name, name, menu, name.equals(current));
            }
        }
        addSeparator(menu);
        addItem("manageAccounts", Language.getString("channelCm.account.manage"), menu);
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        if (listener != null) {
            listener.channelMenuItemClicked(e, channel);
        }
    }
    
}
