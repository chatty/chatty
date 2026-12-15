
package chatty.gui;

import chatty.lang.Language;
import chatty.util.ElapsedTime;
import chatty.util.IconManager;
import chatty.util.dnd.DockPopout;
import chatty.util.settings.Settings;
import java.awt.Frame;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Manages separate tray icons for popout windows (only "Popout as Window",
 * since dialog popouts belong to the main window), so that each popout window
 * can be minimized to tray individually. A tray icon is only shown while its
 * popout is individually minimized to tray (popouts sent to tray together with
 * the main window are just hidden and shown again with it).
 *
 * @author tduva
 */
public class PopoutTrayManager {

    /**
     * Hue shifts used to tell the tray icons of several popouts apart. The
     * first one is the unchanged icon.
     */
    private static final float[] HUE_SHIFTS = new float[]{
        0, 1/6f, -1/6f, 2/6f, -2/6f, 3/6f
    };

    private final Settings settings;
    private final Consumer<DockPopout> closeAction;

    private final Map<DockPopout, TrayIconManager> icons = new HashMap<>();
    private final Map<DockPopout, Integer> colors = new HashMap<>();
    private final Map<DockPopout, String> titles = new HashMap<>();
    private final Set<DockPopout> inTray = new HashSet<>();
    private final Map<DockPopout, ComponentListener> shownListeners = new HashMap<>();
    private final List<TrayIconManager> hiddenIcons = new ArrayList<>();
    /**
     * All open popouts that can have a tray icon, even if none was created yet.
     */
    private final Set<DockPopout> popouts = new HashSet<>();

    /**
     *
     * @param settings The settings
     * @param closeAction Performs closing a popout like when the user closed
     * the window directly
     */
    public PopoutTrayManager(Settings settings, Consumer<DockPopout> closeAction) {
        this.settings = settings;
        this.closeAction = closeAction;
    }
    
    public void popoutAdded(DockPopout popout) {
        if (!(popout.getWindow() instanceof Frame)) {
            return;
        }
        popouts.add(popout);
        boolean showAlways = settings.getBoolean("trayIconAlways")
                && settings.getBoolean("trayPopoutIndividual");
        if (showAlways) {
            TrayIconManager icon = getIcon(popout);
            icon.setIconVisible(true);
        }
        if ((((Frame)popout.getWindow()).getExtendedState() & Frame.ICONIFIED) == Frame.ICONIFIED) {
            popoutMinimized(popout);
        }
    }
    
    public void updateShowIconSettings() {
        boolean keepVisible = settings.getBoolean("trayIconAlways")
                && settings.getBoolean("trayPopoutIndividual");
        for (DockPopout popout : popouts) {
            if (!inTray.contains(popout)) {
                TrayIconManager icon = keepVisible ? getIcon(popout) : icons.get(popout);
                if (icon != null) {
                    icon.setIconVisible(keepVisible);
                }
            }
        }
    }
    
    public void hideIcons() {
        for (TrayIconManager icon : icons.values()) {
            if (icon.isAvailable()) {
                hiddenIcons.add(icon);
                icon.setIconVisible(false);
            }
        }
    }
    
    public void restoreHiddenIcons() {
        for (TrayIconManager icon : hiddenIcons) {
            // If popout was closed just ignore adding it
            if (icons.values().contains(icon)) {
                icon.setIconVisible(true);
            }
        }
        hiddenIcons.clear();
    }

    /**
     * Minimize the given popout to tray, if minimizing to tray is enabled.
     *
     * @param popout The popout
     */
    public void popoutMinimized(DockPopout popout) {
        if (settings.getBoolean("minimizeToTray")
                && settings.getBoolean("trayPopoutIndividual")) {
            minimizeToTray(popout);
        }
    }

    /**
     * Minimize the given popout to tray (if it is a Frame). If the tray is not
     * available the window is just minimized normally.
     *
     * @param popout The popout
     * @return true if the popout is now in the tray
     */
    public boolean minimizeToTray(DockPopout popout) {
        if (!(popout.getWindow() instanceof Frame)) {
            return false;
        }
        Frame frame = (Frame) popout.getWindow();
        if ((frame.getExtendedState() & Frame.ICONIFIED) != Frame.ICONIFIED) {
            frame.setExtendedState(frame.getExtendedState() | Frame.ICONIFIED);
        }
        TrayIconManager icon = getIcon(popout);
        icon.setIconVisible(true);
        if (icon.isAvailable()) {
            // Remove from taskbar, but only if tray icon was actually added
            frame.setVisible(false);
            inTray.add(popout);
            return true;
        }
        return false;
    }

    /**
     * Show the given popout again, if it was minimized to tray, and remove its
     * tray icon.
     *
     * @param popout The popout
     */
    public void restore(DockPopout popout) {
        if (!inTray.remove(popout) && popout.getWindow().isVisible()) {
            return;
        }
        TrayIconManager icon = icons.get(popout);
        boolean keepVisible = settings.getBoolean("trayIconAlways") && settings.getBoolean("trayPopoutIndividual");
        if (icon != null && !keepVisible) {
            icon.setIconVisible(false);
        }
        if (popout.getWindow() instanceof Frame) {
            Frame frame = (Frame) popout.getWindow();
            frame.setVisible(true);
            frame.setExtendedState(frame.getExtendedState() & ~Frame.ICONIFIED);
            frame.toFront();
        }
    }

    /**
     * Should be called when the popout is closed, to remove the tray icon.
     *
     * @param popout The popout
     */
    public void popoutClosed(DockPopout popout) {
        popouts.remove(popout);
        inTray.remove(popout);
        colors.remove(popout);
        titles.remove(popout);
        TrayIconManager icon = icons.remove(popout);
        if (icon != null) {
            icon.dispose();
        }
        ComponentListener shownListener = shownListeners.remove(popout);
        if (shownListener != null) {
            popout.getWindow().removeComponentListener(shownListener);
        }
    }

    /**
     * Set the title of the popout, which is used for the tray icon tooltip.
     *
     * @param popout The popout
     * @param title The title
     */
    public void setTitle(DockPopout popout, String title) {
        titles.put(popout, title);
        TrayIconManager icon = icons.get(popout);
        if (icon != null) {
            icon.setTooltipText(makeTooltip(popout));
        }
    }

    /**
     * Update the images of all tray icons, e.g. after the setting whether to
     * use different colors changed.
     */
    public void updateImages() {
        for (Map.Entry<DockPopout, TrayIconManager> entry : icons.entrySet()) {
            TrayIconManager icon = entry.getValue();
            icon.setImage(makeImage(entry.getKey(), icon.getIconSize()));
        }
    }

    /**
     * Remove all tray icons, e.g. when exiting the program.
     */
    public void dispose() {
        for (DockPopout popout : new ArrayList<>(icons.keySet())) {
            popoutClosed(popout);
        }
    }

    private TrayIconManager getIcon(DockPopout popout) {
        TrayIconManager icon = icons.get(popout);
        if (icon == null) {
            if (!colors.containsKey(popout)) {
                colors.put(popout, getUnusedColor());
            }
            icon = new TrayIconManager(
                    size -> makeImage(popout, size),
                    makeTooltip(popout),
                    new String[]{"show", Language.getString("trayCm.show")},
                    new String[]{"close", Language.getString("trayCm.closePopout")});
            icon.addActionListener(new IconListener(popout));
            icons.put(popout, icon);

            // In case the window is shown by something else
            ComponentListener shownListener = new ComponentAdapter() {

                @Override
                public void componentShown(ComponentEvent e) {
                    /**
                     * On startup when loading layout with minimized popouts
                     * popoutAdded() minimized the popout to tray, but this
                     * listener immediately removed it again, possibly some sort
                     * of weird event order or something setting is visible and
                     * invisible again. Either way, check if it's visible at
                     * this point to prevent a hidden window from being entirely
                     * inaccessible from the user.
                     */
                    if (!e.getComponent().isVisible()) {
                        return;
                    }
                    if (inTray.remove(popout)) {
                        TrayIconManager icon = icons.get(popout);
                        if (icon != null) {
                            icon.setIconVisible(false);
                        }
                    }
                }
            };
            popout.getWindow().addComponentListener(shownListener);
            shownListeners.put(popout, shownListener);
        }
        return icon;
    }

    private Image makeImage(DockPopout popout, int size) {
        Image image = IconManager.getPopoutTrayIcon(size);
        if (settings.getBoolean("trayPopoutColors")) {
            Integer color = colors.get(popout);
            if (color != null) {
                image = IconManager.shiftHue(image, HUE_SHIFTS[color % HUE_SHIFTS.length]);
            }
        }
        return image;
    }

    private String makeTooltip(DockPopout popout) {
        String title = titles.get(popout);
        if (title == null) {
            title = "Chatty";
        }
        return Language.getString("tray.popoutTooltip", title);
    }

    /**
     * Get the lowest color index that isn't used by any currently open popout,
     * so a popout keeps its color as long as it's open.
     *
     * @return The color index
     */
    private int getUnusedColor() {
        List<Integer> used = new ArrayList<>(colors.values());
        int i = 0;
        while (used.contains(i)) {
            i++;
        }
        return i;
    }

    private class IconListener implements ActionListener {

        private final DockPopout popout;
        private final ElapsedTime lastEvent = new ElapsedTime();

        IconListener(DockPopout popout) {
            this.popout = popout;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            String cmd = e.getActionCommand();
            if (cmd == null
                    || cmd.equals("show")
                    || cmd.equals("doubleClick")
                    || (cmd.equals("singleClick") && settings.getBoolean("singleClickTrayOpen"))) {
                /**
                 * Prevent triggering several times, for example when both the
                 * mouse listener and the action listener fire.
                 */
                if (lastEvent.millisElapsed(80)) {
                    lastEvent.set();
                    if (!popout.getWindow().isVisible()) {
                        restore(popout);
                    }
                    else {
                        minimizeToTray(popout);
                    }
                }
            }
            else if (cmd.equals("close")) {
                // Show first, so a closing dialog makes sense
                restore(popout);
                closeAction.accept(popout);
            }
        }

    }

}
