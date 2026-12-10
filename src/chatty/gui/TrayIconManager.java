
package chatty.gui;

import chatty.lang.Language;
import chatty.util.IconManager;
import chatty.util.IconManager.CustomIcon;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.logging.Logger;

/**
 * Allows adding/removing of a tray icon with a popup menu. It is added
 * automatically if a tray notification is shown (displayInfo()) and can also
 * be shown/hidden manually.
 * 
 * @author tduva
 */
public class TrayIconManager {
    
    private static final Logger LOGGER = Logger.getLogger(TrayIconManager.class.getName());
    
    private final SystemTray tray;
    private final TrayIcon trayIcon;
    private final PopupMenu popup;
    
    private final int iconSize;
    private final List<ActionListener> actionListeners = new ArrayList<>();
    private final List<MouseListener> mouseListeners = new ArrayList<>();

    private boolean iconAdded;

    /**
     * Creates the tray icon for the main window, with "Show" and "Exit" in the
     * context menu.
     */
    public TrayIconManager() {
        this(IconManager::getTrayIcon, "Chatty",
                new String[]{"show", Language.getString("trayCm.show")},
                new String[]{"closeToTray", Language.getString("trayCm.closeToTray")},
                new String[]{"exit", Language.getString("trayCm.exit")});
    }

    /**
     * Creates a tray icon (not added to the tray yet).
     *
     * @param imageSource Provides the image for the size of the tray icon
     * @param tooltip The initial tooltip
     * @param menuItems The context menu items, each consisting of the action
     * command and the label
     */
    public TrayIconManager(IntFunction<Image> imageSource, String tooltip, String[]... menuItems) {
        if (SystemTray.isSupported()) {
            tray = SystemTray.getSystemTray();

            popup = new PopupMenu();
            for (String[] item : menuItems) {
                MenuItem menuItem = new MenuItem(item[1]);
                menuItem.setActionCommand(item[0]);
                popup.add(menuItem);
            }

            Dimension iconDimension = tray.getTrayIconSize();
            iconSize = Math.min(iconDimension.width, iconDimension.height);
            LOGGER.info("Creating TrayIcon ("+iconDimension.width+"x"+iconDimension.height+")");
            Image image = imageSource.apply(iconSize);
            trayIcon = new TrayIcon(image, tooltip);
            trayIcon.setImageAutoSize(true);
            trayIcon.setPopupMenu(popup);
        } else {
            tray = null;
            trayIcon = null;
            popup = null;
            iconSize = 16;
        }
    }

    /**
     * The size of the tray icon (width and height) as reported by the system.
     *
     * @return The size, or 16 if the tray isn't supported
     */
    public int getIconSize() {
        return iconSize;
    }

    /**
     * Change the image of the tray icon. Does nothing if the tray is not
     * available.
     *
     * @param image The new image
     */
    public void setImage(Image image) {
        if (trayIcon != null) {
            trayIcon.setImage(image);
        }
    }

    /**
     * Removes the icon from the tray and removes all listeners added through
     * this class. The icon should not be used anymore afterwards.
     */
    public void dispose() {
        if (trayIcon != null) {
            removeIcon();
            for (ActionListener listener : actionListeners) {
                trayIcon.removeActionListener(listener);
                popup.removeActionListener(listener);
            }
            for (MouseListener listener : mouseListeners) {
                trayIcon.removeMouseListener(listener);
            }
            actionListeners.clear();
            mouseListeners.clear();
        }
    }
    
    /**
     * Displays a tray icon info message.
     * 
     * @param title The title to use
     * @param message The main message text to use
     */
    public void displayInfo(String title, String message) {
        if (trayIcon != null) {
            addIcon();
            trayIcon.displayMessage(title, message, TrayIcon.MessageType.NONE);
        }
    }
    
    /**
     * Sets the tooltip of the tray icon. Does nothing if the tray is not
     * available.
     *
     * @param text The text to set the tooltip to
     */
    public void setTooltipText(String text) {
        if (trayIcon != null) {
            trayIcon.setToolTip(text);
        }
    }
    
    /**
     * Adds an ActionListener to the tray icon and the tray popoup menu. Does
     * nothing if the tray is not available.
     * 
     * @param listener The ActionListener to add to the icon and menu
     */
    public void addActionListener(ActionListener listener) {
        if (trayIcon != null) {
            trayIcon.addActionListener(listener);
            actionListeners.add(listener);
            /**
             * Show with single-click. Just keeping the ActionListener in case
             * the MouseListener doesn't work or the ActionListener is triggered
             * via different ways as well.
             */
            MouseListener mouseListener = new MouseAdapter() {
                
                @Override
                public void mouseClicked(MouseEvent e) {
                    // Checking just isPopupTrigger() didn't seem to work
                    if (!e.isPopupTrigger() && e.getButton() == MouseEvent.BUTTON1) {
                        if (e.getClickCount() % 2 == 0) {
                            /**
                             * The action listener above may already trigger for
                             * double-clicks, but this allows for quicker toggle
                             * (at least on Windows 7).
                             */
                            listener.actionPerformed(new ActionEvent(e, ActionEvent.ACTION_FIRST, "doubleClick"));
                        }
                        else {
                            listener.actionPerformed(new ActionEvent(e, ActionEvent.ACTION_FIRST, "singleClick"));
                        }
                    }
                }

            };
            trayIcon.addMouseListener(mouseListener);
            mouseListeners.add(mouseListener);
            popup.addActionListener(listener);
        }
    }
    
    /**
     * Adds the tray icon if the tray is available and the icon isn't already
     * added.
     */
    private void addIcon() {
        if (tray != null && !iconAdded && !isIconAdded()) {
            try {
                tray.add(trayIcon);
                iconAdded = true;
            } catch (AWTException ex) {
                LOGGER.warning("Error adding tray icon: " + ex.getLocalizedMessage());
            }
        }
    }

    /**
     * Removes the tray icon if the tray is available and the icon is currently
     * added.
     */
    private void removeIcon() {
        if (iconAdded && tray != null) {
            tray.remove(trayIcon);
            iconAdded = false;
        }
    }
    
    private boolean isIconAdded() {
        for (TrayIcon icon : tray.getTrayIcons()) {
            if (icon == trayIcon) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Adds or removes the tray icon. If the icon is already visible, then
     * setting is as visible does nothing (and the same applies for making it
     * invisible).
     *
     * @param visible true to show the icon, false to hide it
     */
    public void setIconVisible(boolean visible) {
        if (visible) {
            addIcon();
        } else {
            removeIcon();
        }
    }
    
    /**
     * Test if SystemTray is supported and the TrayIcon is actually currently
     * added.
     * 
     * @return 
     */
    public boolean isAvailable() {
        return SystemTray.isSupported() && isIconAdded();
    }
    
}
