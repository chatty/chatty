
package chatty.gui.components.menus;

import chatty.lang.Language;
import java.awt.event.ActionEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * Context menu for the Highlights/Ignored Messages dialog (also used for Stream
 * Chat dialog currently).
 * 
 * @author tduva
 */
public class HighlightsContextMenu extends ContextMenu {

    public HighlightsContextMenu(boolean isDocked, boolean autoOpen, long showLegacyValue, long channelLogoValue, long showChannelNameValue) {
        addItem("clearHighlights", Language.getString("highlightedDialog.cm.clear"));
        addSeparator();
        addCheckboxItem("dockToggleDocked", Language.getString("cm.dockAsTab"), isDocked);
        addCheckboxItem("dockToggleAutoOpenActivity", Language.getString("cm.openOnMessage"), autoOpen);
        addSeparator();
        RoutingTargetContextMenu.addChannelLogoOptions(this, channelLogoValue);
        RoutingTargetContextMenu.addShowChannelNameOptions(this, showChannelNameValue);
        addLegacyChannelNameOptions(showLegacyValue);
    }
    
    private void addLegacyChannelNameOptions(long showLegacyValue) {
        Map<Long, String> showLegacyOptions = new HashMap<>();
        showLegacyOptions.put(0L, Language.getString("settings.general.off"));
        showLegacyOptions.put(1L, Language.getString("highlightsCm.legacyChannelName.option1"));
        ContextMenuHelper.addNumericOptions(this, Language.getString("highlightsCm.legacyChannelName"), "legacyChannelName", showLegacyValue, showLegacyOptions);
        getItem("legacyChannelName1").setToolTipText(Language.getString("highlightsCm.legacyChannelName.tip"));
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        for (ContextMenuListener l : getContextMenuListeners()) {
            l.menuItemClicked(e);
        }
    }
    
}
