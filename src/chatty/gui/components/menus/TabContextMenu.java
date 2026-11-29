
package chatty.gui.components.menus;

import chatty.Helper;
import chatty.Room;
import chatty.gui.Channels;
import chatty.gui.components.Channel;
import chatty.gui.components.settings.TabSettings;
import chatty.lang.Language;
import chatty.util.StringUtil;
import chatty.util.commands.Parameters;
import chatty.util.dnd.DockContent;
import chatty.util.settings.Settings;
import java.awt.event.ActionEvent;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import javax.swing.JMenu;
import javax.swing.JMenuItem;

/**
 * The Context Menu that appears on the tab bar.
 * 
 * @author tduva
 */
public class TabContextMenu extends ContextMenu {

    private final ContextMenuListener listener;
    private final DockContent content;
    
    public TabContextMenu(ContextMenuListener listener, DockContent content, Map<String, Collection<DockContent>> closeInfo, Settings settings) {
        this.listener = listener;
        this.content = content;
        
        String typeLabel = TabSettings.tabPosLabel(content.getId().substring(0, 1));
        
        //--------------------------
        // Popout
        //--------------------------
        addItem("popoutChannel", Language.getString("tabCm.popout", content.getTitle()));
        addItem("popoutChannelWindow", Language.getString("tabCm.popoutWindow"));
        addSeparator();
        
        //--------------------------
        // Close Tabs
        //--------------------------
        addItem("closeChannel", Language.getString("dialog.button.close"));
        
        String closeTabsMenu = Language.getString("tabCm.thisPane");
        String closeAllMenu = Language.getString("tabCm.allTabs");
        String closeMenuName = Language.getString("tabCm.closeTabs");
        
        JMenu closeMenu = new JMenu(closeMenuName);
        JMenu closeMenuThis = new JMenu(closeTabsMenu);
        JMenu closeMenuAll = new JMenu(closeAllMenu);
        
        registerSubmenu(closeMenu);
        registerSubmenu(closeMenuThis);
        registerSubmenu(closeMenuAll);
        
        addNumItem("closeAllTabsButCurrent", Language.getString("tabCm.exceptCurrent"), closeTabsMenu, closeInfo);
        addNumItem("closeAllTabsToLeft", Language.getString("tabCm.toLeft"), closeTabsMenu, closeInfo);
        addNumItem("closeAllTabsToRight", Language.getString("tabCm.toRight"), closeTabsMenu, closeInfo);
        addSeparator(closeTabsMenu);
        addNumItem("closeAllTabsOffline", Language.getString("tabCm.offline"), closeTabsMenu, closeInfo);
        addSeparator(closeTabsMenu);
        addNumItem("closeAllTabs", Language.getString("tabCm.all"), closeTabsMenu, closeInfo);
        
        addNumItem("closeAllTabs2ButCurrent", Language.getString("tabCm.exceptCurrent"), closeAllMenu, closeInfo);
        addSeparator(closeAllMenu);
        addNumItem("closeAllTabs2Offline", Language.getString("tabCm.offline"), closeAllMenu, closeInfo);
        addSeparator(closeAllMenu);
        addNumItem("closeAllTabs2", Language.getString("tabCm.all"), closeAllMenu, closeInfo);
        
        closeMenu.add(closeMenuThis);
        closeMenu.add(closeMenuAll);
        
        addCheckboxItem("tabsCloseSameType", Language.getString("tabCm.sameType"), closeMenuName, settings.getBoolean("closeTabsSameType"));
        getItem("tabsCloseSameType").setToolTipText(Language.getString("tabCm.sameType.tip", typeLabel));
        
        add(closeMenu);
        
        //--------------------------
        // Order
        //--------------------------
        String customOrderMenuName = Language.getString("tabCm.thisTab");
        String customOrderMenuName2 = typeLabel;
        String orderMenuName = Language.getString("tabCm.order");
        JMenu orderMenu = new JMenu(orderMenuName);
        JMenu customOrderMenu = new JMenu(customOrderMenuName);
        JMenu customOrderMenu2 = new JMenu(customOrderMenuName2);
        registerSubmenu(orderMenu);
        registerSubmenu(customOrderMenu);
        registerSubmenu(customOrderMenu2);
        orderMenu.add(customOrderMenu);
        orderMenu.add(customOrderMenu2);
        addCheckboxItem("tabsAutoSort", Language.getString("tabCm.resortOnChanges"), orderMenuName, settings.getBoolean("tabsAutoSort"));
        getItem("tabsAutoSort").setToolTipText(Language.getString("tabCm.resortOnChanges.tip"));
        orderMenu.addSeparator();
        addItem("tabsSort", Language.getString("tabCm.resortAll"), orderMenuName);
        
        Map<Long, List<String>> posIds = Channels.getTabPosIds(settings);
        addPosItems(posIds, Channels.getTabPos(settings, content.getId()), customOrderMenuName, "tabsPosTab");
        addPosItems(posIds, Channels.getTabPos(settings, content.getId().substring(0, 1)), customOrderMenuName2, "tabsPosType");
        
        addSeparator();
        add(orderMenu);
        
        //--------------------------
        // Custom Commands
        //--------------------------
        if (content instanceof Channels.DockChannelContainer
                && ((Channels.DockChannelContainer)content).getContent().getType() == Channel.Type.CHANNEL) {
            Channel chan = (Channel) content.getComponent();
            CommandMenuItems.addCommands(CommandMenuItems.MenuType.CHANNEL, this, Helper.createRoomParameters(chan.getRoom()));
        }
    }
    
    private void addPosItems(Map<Long, List<String>> posIds, long pos, String menuName, String actionName) {
        for (long i=-10;i<=10;i++) {
            String title = String.valueOf(i);
            switch ((int)i) {
                case -10:
                    title += " "+Language.getString("tabCm.pos.front");
                    break;
                case 0:
                    title += " "+Language.getString("tabCm.pos.default");
                    break;
                case 10:
                    title += " "+Language.getString("tabCm.pos.back");
                    break;
            }
            if (i != 0 && posIds.containsKey(i)) {
                List<String> ids = posIds.get(i);
                title += " / "+StringUtil.shortenTo(StringUtil.join(ids, ", "), 30);
            }
            addRadioItem(actionName+i, title, actionName, menuName);
        }
        JMenuItem tabsPosItem = getItem(actionName+pos);
        if (tabsPosItem != null) {
            tabsPosItem.setSelected(true);
        }
    }
    
    private void addNumItem(String cmd, String label, String submenu, Map<String, Collection<DockContent>> info) {
        if (info.containsKey(cmd)) {
            int size = info.get(cmd).size();
            JMenuItem item = addItem(cmd, String.format("%s (%d)", label, size), submenu);
            if (size == 0) {
                item.setEnabled(false);
            }
        }
        else {
            addItem(cmd, label, submenu);
        }
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        if (listener != null) {
            listener.tabMenuItemClicked(e, content);
        }
    }
    
}
