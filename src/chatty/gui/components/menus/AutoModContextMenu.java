
package chatty.gui.components.menus;

import chatty.gui.DockedDialogHelper;
import chatty.gui.components.AutoModDialog;
import chatty.lang.Language;
import java.awt.event.ActionEvent;

/**
 *
 * @author tduva
 */
public class AutoModContextMenu extends ContextMenu {

    private final AutoModDialog.Item item;
    private final AutoModContextMenuListener listener;
    
    public AutoModContextMenu(AutoModDialog.Item item, DockedDialogHelper dockedHelper, AutoModContextMenuListener listener) {
        if (item != null) {
            addItem("approve", Language.getString("autoModCm.approve")).setMnemonic('A');
            addItem("reject", Language.getString("autoModCm.deny")).setMnemonic('D');
            addSeparator();
            addItem("copy", Language.getString("autoModCm.copy"));
            addItem("user", Language.getString("autoModCm.user"));
            addSeparator();
        }
        addItem("help", Language.getString("dialog.button.help"));
        addSeparator();
        addItem("close", Language.getString("autoModCm.close")).setMnemonic('Q');
        addSeparator();
        dockedHelper.addToContextMenu(this);
        
        this.item = item;
        this.listener = listener;
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        this.listener.itemClicked(item, e);
    }

    public static interface AutoModContextMenuListener {

        public void itemClicked(AutoModDialog.Item item, ActionEvent e);
    }
}
