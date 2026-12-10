
package chatty.util;

import chatty.Chatty;
import chatty.gui.MainGui;
import chatty.util.IconManager.CustomIcon.Type;
import java.awt.Color;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.FilteredImageSource;
import java.awt.image.RGBImageFilter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Logger;
import javax.swing.ImageIcon;

/**
 * Allows setting custom window/notification icons.
 * 
 * @author tduva
 */
public class IconManager {
    
    private static final Logger LOGGER = Logger.getLogger(IconManager.class.getName());
    
    private static List<CustomIcon> customIcons;
    
    //==========================
    // Custom Icons
    //==========================
    
    /**
     * Set custom window icons, straight from the setting.
     * 
     * @param icons 
     */
    public static void setCustomIcons(List<String> icons) {
        List<CustomIcon> result = new ArrayList<>();
        for (String path : icons) {
            CustomIcon.Type type = CustomIcon.Type.ALL;
            for (CustomIcon.Type t : CustomIcon.Type.values()) {
                String prefix = "["+t.id+"]";
                if (path.startsWith(prefix)) {
                    path = path.substring(prefix.length());
                    type = t;
                }
            }
            Path absolutePath = Chatty.toAbsolutePathWdir(Paths.get(path));
            if (absolutePath.toFile().isFile()) {
                try {
                    ImageIcon image = new ImageIcon(absolutePath.toString());
                    result.add(new CustomIcon(type,image));
                } catch (Exception ex) {
                    LOGGER.warning(String.format("Error creating custom icon: %s [%s]", path, ex));
                }
            } else {
                LOGGER.warning(String.format("Error creating custom icon: %s [not a file]", path));
            }
        }
        if (!result.isEmpty()) {
            // Set result and make debug output
            customIcons = result;
            StringBuilder b = new StringBuilder();
            for (CustomIcon ci : result) {
                if (b.length() > 0) {
                    b.append("/");
                }
                b.append("[").append(ci.type).append("]");
                b.append(ci.icon.getIconWidth()).append("x").append(ci.icon.getIconHeight());
            }
            LOGGER.info(String.format("Created %s custom icons (%s)",
                    result.size(),
                    b.toString()));
        }
    }
    
    public static class CustomIcon {

        public enum Type {

            ALL("all"), MAIN("main"), TRAY("tray"), NOTIFICATION("notif"),
            LIVE("live"), HELP("help"), DEBUG("debug"), POPOUT("popout"),
            TRAY_POPOUT("traypopout");
            
            public final String id;

            Type(String id) {
                this.id = id;
            }

        }

        public final Type type;
        public final ImageIcon icon;

        public CustomIcon(Type type, ImageIcon icon) {
            this.icon = icon;
            this.type = type;
        }

    }
    
    //==========================
    // Single Icon
    //==========================
    public static ImageIcon getNotificationIcon() {
        return new ImageIcon(getSingleIcon(Type.NOTIFICATION, 16));
    }
    
    public static Image getTrayIcon(int size) {
        return getSingleIcon(Type.TRAY, size);
    }
    
    /**
     * Get a single custom icon (or default main icon as backup) of the given
     * type and size. Assumes width is equal to height. Most icons should
     * probably be like that, but if it this causes issues it should be
     * improved.
     * 
     * @param type The type to prefer, if none found icons of the type ALL will
     * be tried as well
     * @param size 
     * @return A fitting custom icon, or a default icon
     */
    public static Image getSingleIcon(Type type, int size) {
        return getSingleIcon(size, "app_main", type, Type.ALL);
    }

    /**
     * Get the icon for a popout window tray icon. Prefers custom icons of the
     * types "traypopout", "popout" and then untyped custom icons (in that
     * order), with the default popout icon as backup.
     *
     * @param size The size of the icon (width and height)
     * @return The image, never null
     */
    public static Image getPopoutTrayIcon(int size) {
        return getSingleIcon(size, "app_popout", Type.TRAY_POPOUT, Type.POPOUT, Type.ALL);
    }

    /**
     * Get a single custom icon of the first given type that has a custom icon,
     * or the default icon with the given name as backup.
     *
     * @param size The size (width and height)
     * @param defaultName The base name of the default icon, without the size
     * suffix and file extension (e.g. "app_main")
     * @param types The custom icon types to try, in order
     * @return The image, never null
     */
    private static Image getSingleIcon(int size, String defaultName, Type... types) {
        if (customIcons != null) {
            for (Type type : types) {
                ImageIcon bestFit = getBestFit(customIcons, type, size, size);
                if (bestFit != null) {
                    if (bestFit.getIconWidth() != size || bestFit.getIconHeight() != size) {
                        return bestFit.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
                    }
                    return bestFit.getImage();
                }
            }
        }
        // If no icon was returned yet (even if customIcons is there, type may
        // not match), then use defaults
        if (size <= 16) {
            return createScaledDefaultImage(defaultName+"_16.png", size);
        }
        else {
            return createScaledDefaultImage(defaultName+"_64.png", size);
        }
    }

    /**
     * Create a copy of the given image with the hue of all pixels shifted by
     * the given amount. Brightness, saturation and transparency stay the same.
     *
     * @param image The image
     * @param hueShift The amount to shift the hue by, where 1.0 is a full
     * rotation (so e.g. 1/6f is 60 degrees)
     * @return The new image, or the given image if the shift is 0
     */
    public static Image shiftHue(Image image, float hueShift) {
        if (hueShift == 0) {
            return image;
        }
        RGBImageFilter filter = new RGBImageFilter() {

            {
                canFilterIndexColorModel = true;
            }

            @Override
            public int filterRGB(int x, int y, int rgb) {
                int alpha = rgb & 0xFF000000;
                float[] hsb = Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
                int shifted = Color.HSBtoRGB(hsb[0] + hueShift, hsb[1], hsb[2]);
                return alpha | (shifted & 0x00FFFFFF);
            }
        };
        return Toolkit.getDefaultToolkit().createImage(new FilteredImageSource(image.getSource(), filter));
    }
    
    /**
     * Find the image that best fits the given size, preferring larger images so
     * they can be scaled down better. Not perfect, but should do for now.
     * 
     * @param imgs The custom icons to get the image from
     * @param type Restrict custom icon to this type
     * @param width The target width
     * @param height The target height
     * @return The image with the best size and matching the type, or null if
     * none was found
     */
    public static ImageIcon getBestFit(Collection<CustomIcon> imgs, Type type, int width, int height) {
        ImageIcon bestFit = null;
        for (CustomIcon ci : imgs) {
            if (ci.type != type) {
                continue;
            }
            ImageIcon icon = ci.icon;
            if ((bestFit == null)
                    || (icon.getIconWidth() == width && icon.getIconHeight() == height)) {
                bestFit = icon;
            }
            else {
                int wDist = icon.getIconWidth() - width;
                int hDist = icon.getIconHeight() - height;
                int wDistB = bestFit.getIconWidth() - width;
                int hDistB = bestFit.getIconHeight() - height;
//                System.out.println(String.format("%dx%d [%dx%d] wDist: %d hDist: %d",
//                        icon.getIconWidth(),
//                        icon.getIconHeight(),
//                        bestFit.getIconWidth(),
//                        bestFit.getIconHeight(),
//                        wDist,
//                        hDist));
                if ((wDist > 0 && hDist > 0) && (wDistB < 0 || hDistB < 0)) {
                    bestFit = icon;
                }
                else if (wDistB < 0 || hDistB < 0) {
                    if (Math.abs(wDist) + Math.abs(hDist) < Math.abs(wDistB) + Math.abs(hDistB)) {
                        bestFit = icon;
                    }
                }
            }
        }
        return bestFit;
    }
    
    /**
     * Load and resize image. Assumes width == height.
     *
     * @param name
     * @param size
     * @return
     */
    private static Image createScaledDefaultImage(String name, int size) {
        ImageIcon icon = new ImageIcon(Toolkit.getDefaultToolkit().createImage(MainGui.class.getResource(name)));
        if (icon.getIconWidth() != size) {
            return icon.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        }
        return icon.getImage();
    }
    
    //==========================
    // Icon Lists
    //==========================
    public static List<Image> getMainIcons() {
        List<Image> result = getCustomIcons(Type.MAIN);
        if (!result.isEmpty()) {
            return result;
        }
        ArrayList<Image> windowIcons = new ArrayList<>();
        windowIcons.add(createDefaultImage("app_main_16.png"));
        windowIcons.add(createDefaultImage("app_main_64.png"));
        windowIcons.add(createDefaultImage("app_main_128.png"));
        return windowIcons;
    }
    
    public static List<Image> getLiveIcons() {
        List<Image> result = getCustomIcons(Type.LIVE);
        if (!result.isEmpty()) {
            return result;
        }
        ArrayList<Image> windowIcons = new ArrayList<>();
        windowIcons.add(createDefaultImage("app_live_16.png"));
        windowIcons.add(createDefaultImage("app_live_64.png"));
        windowIcons.add(createDefaultImage("app_live_128.png"));
        return windowIcons;
    }
    
    public static List<Image> getHelpIcons() {
        List<Image> result = getCustomIcons(Type.HELP);
        if (!result.isEmpty()) {
            return result;
        }
        ArrayList<Image> windowIcons = new ArrayList<>();
        windowIcons.add(createDefaultImage("app_help_16.png"));
        windowIcons.add(createDefaultImage("app_help_64.png"));
        windowIcons.add(createDefaultImage("app_help_128.png"));
        return windowIcons;
    }
    
    public static List<Image> getDebugIcons() {
        List<Image> result = getCustomIcons(Type.DEBUG);
        if (!result.isEmpty()) {
            return result;
        }
        ArrayList<Image> windowIcons = new ArrayList<>();
        windowIcons.add(createDefaultImage("app_debug_16.png"));
        windowIcons.add(createDefaultImage("app_debug_64.png"));
        windowIcons.add(createDefaultImage("app_debug_128.png"));
        return windowIcons;
    }
    
    public static List<Image> getPopoutIcons() {
        List<Image> result = getCustomIcons(Type.POPOUT);
        if (!result.isEmpty()) {
            return result;
        }
        ArrayList<Image> windowIcons = new ArrayList<>();
        windowIcons.add(createDefaultImage("app_popout_16.png"));
        windowIcons.add(createDefaultImage("app_popout_64.png"));
        windowIcons.add(createDefaultImage("app_popout_128.png"));
        return windowIcons;
    }
    
    /**
     * Get the images defined in the icons setting, preferring the exact type,
     * but if no images were found falling back to the ALL type.
     *
     * @param type
     * @return A list with images, or an empty list if no matches found
     */
    private static List<Image> getCustomIcons(Type type) {
        // Prefer exact type
        List<Image> result = getCustomIcons2(type);
        if (result.isEmpty()) {
            result = getCustomIcons2(Type.ALL);
        }
        return result;
    }
    
    private static List<Image> getCustomIcons2(Type type) {
        List<Image> result = new ArrayList<>();
        if (customIcons == null) {
            return result;
        }
        for (CustomIcon ci : customIcons) {
            if (ci.type == type) {
                result.add(ci.icon.getImage());
            }
        }
        return result;
    }
    
    private static Image createDefaultImage(String name) {
        return Toolkit.getDefaultToolkit().createImage(MainGui.class.getResource(name));
    }
    
}
