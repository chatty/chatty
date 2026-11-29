
package chatty.gui.components.menus;

import chatty.Chatty;
import static chatty.gui.components.menus.ContextMenuHelper.ICON_WEB;
import chatty.lang.Language;
import chatty.util.StringUtil;
import chatty.util.api.CachedImage;
import chatty.util.api.usericons.Usericon;
import java.awt.event.ActionEvent;

/**
 *
 * @author tduva
 */
public class UsericonContextMenu extends ContextMenu {

    private final ContextMenuListener listener;
    private final CachedImage<Usericon> usericonImage;
    
    public UsericonContextMenu(CachedImage<Usericon> usericonImage, ContextMenuListener listener) {
        this.listener = listener;
        this.usericonImage = usericonImage;
        Usericon usericon = usericonImage.getObject();

        if (usericon.type == Usericon.Type.CHANNEL_LOGO) {
            addItem("badgeImage", usericonImage.getSizeString(), ContextMenuHelper.ICON_IMAGE);
            addItem("hideChannelLogo", Language.getString("usericonCm.hideChannelLogo"));
            return;
        }
        
        //--------------------
        // General Description
        //--------------------
        if (usericon.metaTitle.isEmpty()) {
            addItem("", Language.getString("usericonCm.badge", usericon.type.label));
        } else {
            addItem("", Language.getString("usericonCm.badge", usericon.metaTitle));
            if (!usericon.metaTitle.equals(usericon.metaDescription) && !usericon.metaDescription.isEmpty()) {
                addItem("", StringUtil.shortenTo(usericon.metaDescription, 30));
            }
        }
        addItem("badgeImage", usericonImage.getSizeString(), ContextMenuHelper.ICON_IMAGE);
        
        if (usericon.source != Usericon.SOURCE_CUSTOM) {
            addSeparator();
            addItem("hideUsericonOfBadgeType", Language.getString("usericonCm.hideType"));
        }
        
        //--------
        // Submenu
        //--------
        String infoMenu = Language.getString("cm.more");
        if (usericon.source == Usericon.SOURCE_CUSTOM) {
            infoMenu = Language.getString("usericonCm.custom");
        }
        if (!usericon.badgeType.isEmpty()) {
            addItem("copyBadgeType", Language.getString("usericonCm.idVersion", usericon.badgeType.toString()), -1, infoMenu, ContextMenuHelper.ICON_COPY);
        }
        if (usericon.restriction != null) {
            if (usericon.restriction.isEmpty()) {
                addItem("", Language.getString("usericonCm.noRestriction"), infoMenu);
            } else {
                addItem("", Language.getString("usericonCm.restriction", usericon.restriction), infoMenu);
            }
        }
        if (!usericon.channelRestriction.isEmpty()) {
            addItem("", Language.getString("usericonCm.channel", usericon.channelRestriction), infoMenu);
        }
        if (usericon.source != Usericon.SOURCE_CUSTOM) {
            if (usericon.badgeType.isEmpty()) {
                addItem("addUsericonOfBadgeType", Language.getString("usericonCm.override", usericon.type.label), infoMenu);
            }
            else {
                addSeparator(infoMenu);
                addItem("addUsericonOfBadgeType", Language.getString("usericonCm.override", String.valueOf(usericon.badgeType)), infoMenu);
                addItem("addUsericonOfBadgeTypeAllVariants", Language.getString("usericonCm.overrideAll", usericon.badgeType.id), infoMenu);
            }
        }
        
        //---------
        // Meta URL
        //---------
        if (!usericon.metaUrl.isEmpty()) {
            addSeparator();
            addItem("usericonUrl", Language.getString("usericonCm.info"), ICON_WEB);
        }
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        if (listener != null) {
            listener.usericonMenuItemClicked(e, usericonImage);
        }
    }
    
}
