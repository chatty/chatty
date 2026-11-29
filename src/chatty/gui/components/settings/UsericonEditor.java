
package chatty.gui.components.settings;

import chatty.Chatty;
import chatty.Chatty.PathType;
import chatty.lang.Language;
import chatty.util.api.usericons.Usericon;
import chatty.util.api.usericons.Usericon.Type;
import chatty.gui.GuiUtil;
import chatty.gui.RegexDocumentFilter;
import chatty.gui.components.LinkLabel;
import chatty.gui.components.LinkLabelListener;
import chatty.util.MiscUtil;
import chatty.util.api.usericons.UsericonFactory;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FilenameFilter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.text.PlainDocument;

/**
 * Table to add/remove/edit usericons (badges).
 * 
 * @author tduva
 */
class UsericonEditor extends TableEditor<Usericon> {
    
    private static final Map<Usericon.Type, String> typeNames;
    
    private MyItemEditor editor;
    private Set<String> types;
    
    public UsericonEditor(JDialog owner, LinkLabelListener linkLabelListener) {
        super(SORTING_MODE_MANUAL, false);
        
        setModel(new MyTableModel());
        setItemEditor(() -> {
            if (editor == null) {
                editor = new MyItemEditor(owner, linkLabelListener);
                editor.setTwitchBadgeTypes(types);
            }
            return editor;
        });
        setRendererForColumn(1, new IdRenderer(getForeground()));
        setRendererForColumn(2, new ImageRenderer(this));
        setRendererForColumn(3, new ChannelRenderer(getForeground()));
    }
    
    /**
     * Names for the usericon types.
     */
    static {
        typeNames = new LinkedHashMap<>();
        typeNames.put(Usericon.Type.ADDON, Language.getString("settings.usericonType.addon"));
        typeNames.put(Usericon.Type.MOD, Language.getString("settings.usericonType.mod"));
        typeNames.put(Usericon.Type.VIP, Language.getString("settings.usericonType.vip"));
        typeNames.put(Usericon.Type.SUB, Language.getString("settings.usericonType.sub"));
        typeNames.put(Usericon.Type.BROADCASTER, Language.getString("settings.usericonType.broadcaster"));
        typeNames.put(Usericon.Type.BOT, Language.getString("settings.usericonType.bot"));
        typeNames.put(Usericon.Type.TWITCH, Language.getString("settings.usericonType.twitch"));
        typeNames.put(Usericon.Type.OTHER, Language.getString("settings.usericonType.other"));
        typeNames.put(Usericon.Type.HL, Language.getString("settings.usericonType.hl"));
        typeNames.put(Usericon.Type.FIRSTMSG, Language.getString("settings.usericonType.firstmsg"));
        typeNames.put(Usericon.Type.ALL, Language.getString("settings.usericonType.all"));
        typeNames.put(Usericon.Type.TURBO, Language.getString("settings.usericonType.turbo"));
        typeNames.put(Usericon.Type.PRIME, Language.getString("settings.usericonType.prime"));
        typeNames.put(Usericon.Type.BITS, Language.getString("settings.usericonType.bits"));
        typeNames.put(Usericon.Type.ADMIN, Language.getString("settings.usericonType.admin"));
        typeNames.put(Usericon.Type.STAFF, Language.getString("settings.usericonType.staff"));
        typeNames.put(Usericon.Type.GLOBAL_MOD, Language.getString("settings.usericonType.global_mod"));
    }
    
    public void setTwitchBadgeTypes(Set<String> types) {
        if (editor != null) {
            editor.setTwitchBadgeTypes(types);
        }
        else {
            this.types = types;
        }
    }
    
    public void addUsericonOfBadgeType(Usericon.Type type, String idVersion) {
        Usericon usericon = UsericonFactory.createCustomIcon(type, idVersion, "", "", "", "");
        addItem(usericon);
    }
    
    private static String getTypeName(Type type) {
        return type.label;
    }
    
    /**
     * The table model defining the columns and what data is returned on which
     * column.
     */
    private static class MyTableModel extends ListTableModel<Usericon> {

        public MyTableModel() {
            super(new String[]{
                Language.getString("settings.usericons.column.type"),
                Language.getString("settings.usericons.column.restriction"),
                Language.getString("settings.usericons.column.image"),
                Language.getString("settings.usericons.column.channel")});
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Usericon icon = get(rowIndex);
            if (columnIndex == 0) {
                if (icon.type == Usericon.Type.TWITCH) {
                    return "["+icon.getIdAndVersion()+"]";
                } else if (!icon.badgeType.isEmpty()) {
                    return getTypeName(icon.type)+" ["+icon.badgeType+"]";
                } else {
                    return getTypeName(icon.type);
                }
            } else if (columnIndex == 1) {
                return icon;
            } else if (columnIndex == 2) {
                return icon;
            } else if (columnIndex == 3) {
                return icon;
            }
            return null;
        }
        
        @Override
        public int getSearchColumn(int column) {
            return 1;
        }
        
        @Override
        public String getSearchValueAt(int row, int column) {
            return get(row).restriction;
        }
        
        @Override
        public Class getColumnClass(int columnIndex) {
            if (columnIndex >= 1) {
                return Usericon.class;
            } else if (columnIndex == 2) {
                return ImageIcon.class;
            } else {
                return String.class;
            }
        }
        
    }
    
    /**
     * The renderer for the restriction column, which shows whether the value
     * is valid.
     */
    private static class IdRenderer extends DefaultTableCellRenderer {
        
        private final Color defaultColor;
        
        IdRenderer(Color defaultColor) {
            this.defaultColor = defaultColor;
        }
        
        @Override
        public void setValue(Object value) {
            if (value == null) {
                setText(null);
                return;
            }
            
            Usericon icon = (Usericon) value;
            
            if (icon.matchType == Usericon.MatchType.UNDEFINED) {
                setText(icon.restriction+" (error)");
                setForeground(Color.red);
            } else {
                setText(icon.restrictionValue
                        +(icon.first ? " (first)" : "")
                        +(icon.stop ? " (stop)" : "")
                        +(!icon.badgeTypeRestriction.isEmpty() ? " ["+icon.badgeTypeRestriction.toString()+"]" : "")
                );
                setForeground(defaultColor);
            }
        }
        
    }
    
    /**
     * The renderer for the image column, displaying the image or the reference
     * to another icon if the filename starts with "$".
     */
    private static class ImageRenderer extends DefaultTableCellRenderer {

        private final JComponent comp;
        
        ImageRenderer(JComponent comp) {
            setHorizontalAlignment(SwingConstants.CENTER);
            this.comp = comp;
        }
        
        @Override
        public void setValue(Object value) {
            if (value == null) {
                setIcon(null);
                setText(null);
                return;
            }
            
            Usericon icon = (Usericon) value;
            
            if (icon.fileName != null && icon.fileName.startsWith("$")) {
                setIcon(null);
                if (icon.fileName.equalsIgnoreCase("$default")) {
                    setText(Language.getString("settings.usericons.defaultBadge"));
                } else {
                    setText(icon.fileName.substring(1));
                }
            } else if (icon.removeBadge) {
                setIcon(null);
                setText(Language.getString("settings.usericons.noImage"));
            } else {
                setIcon(icon.getIcon(1f, 0, (oldImage, newImage, sizeChanged) -> {
                    comp.repaint();
                }).getImageIcon());
                setText(null);
            }
        }
    }
    
    /**
     * The renderer for the channel restriction column, showing if the channel
     * value is valid and displaying the "NOT" if used.
     */
    private static class ChannelRenderer extends DefaultTableCellRenderer {
        
        private final Color defaultColor;
        
        ChannelRenderer(Color defaultColor) {
            this.defaultColor = defaultColor;
        }
        
        @Override
        public void setValue(Object value) {
            if (value == null) {
                setText(null);
                return;
            }
            Usericon icon = (Usericon) value;
            
            if (!icon.channelRestriction.isEmpty() && icon.channel.isEmpty()) {
                setText(icon.channelRestriction+" (error)");
                setForeground(Color.red);
            } else {
                setText((icon.channelInverse ? "NOT " : "") + icon.channel);
                setForeground(defaultColor);
            }
        }
        
    }
    
    /**
     * The editor for a single usericon, which does the most work here, having
     * to load a list of icons for use, creating the icon when selected,
     * updating the preview and so on.
     */
    private static class MyItemEditor implements ItemEditor<Usericon> {

        private static final String HELP = "<html><body style='width:220px;'>"
                + Language.getString("settings.usericons.help");
        
        private static final String ERROR_LOADING_IMAGE = Language.getString("settings.usericons.errorLoading");
        
        private final JDialog dialog;
        
        private final GenericComboSetting<String> fileName;
        private final GenericComboSetting<Type> type;
        private final JTextField restriction = new JTextField(16);
        private final JTextField stream = new JTextField();
        private final JTextField position = new JTextField();
        private final GenericComboSetting<String> idVersion;
        
        private final JButton okButton = new JButton(Language.getString("settings.general.done"));
        private final JButton cancelButton = new JButton(Language.getString("dialog.button.cancel"));
        private final JButton openDir = new JButton(Language.getString("settings.usericons.openDir"));
        private final JButton scanDir = new JButton(Language.getString("settings.usericons.rescan"));
        
        private final JPanel folderPanel;
        
        private final JLabel scanResult = new JLabel(ERROR_LOADING_IMAGE);
        
        private final JLabel preview = new JLabel();
        private boolean save;
        private Usericon currentIcon;
        
        public MyItemEditor(Window owner, LinkLabelListener linkLabelListener) {
            dialog = new JDialog(owner);
            dialog.setLayout(new GridBagLayout());
            dialog.setResizable(false);
            dialog.setModal(true);
            
            type = new GenericComboSetting<>(typeNames);
            type.setToolTipText(Language.getString("settings.usericons.type.tip"));
            type.addActionListener(new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (type.getSettingValue() == Usericon.Type.TWITCH
                            || type.getSettingValue() == Usericon.Type.OTHER) {
                        idVersion.setEnabled(true);
                    } else {
                        idVersion.setEnabled(false);
                        idVersion.setSettingValue("");
                    }
                }
            });
            
            idVersion = new GenericComboSetting<>();
            idVersion.setEditable(true);

            fileName = new GenericComboSetting<>();
            fileName.setEditable(true);
            fileName.addActionListener(new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (e.getActionCommand().equals("comboBoxChanged")) {
                        update();
                    }
                }
            });

            GridBagConstraints gbc;
            
            dialog.add(new LinkLabel(HELP, linkLabelListener), GuiUtil.makeGbc(0, 0, 3, 1));
            
            gbc = GuiUtil.makeGbc(0, 1, 3, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            dialog.add(createMainPanel(), gbc);
            
            folderPanel = createFolderPanel();
            folderPanel.setVisible(false);
            gbc = GuiUtil.makeGbc(0, 2, 3, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            dialog.add(folderPanel, gbc);

            gbc = GuiUtil.makeGbc(0, 6, 1, 1);
            dialog.add(new JLabel(), gbc);
            
            gbc = GuiUtil.makeGbc(1, 6, 1, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.7;
            dialog.add(okButton, gbc);

            gbc = GuiUtil.makeGbc(2, 6, 1, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.3;
            dialog.add(cancelButton, gbc);
            
            ActionListener buttonAction = new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (e.getSource() == okButton) {
                        save = true;
                    }
                    if (e.getSource() == okButton || e.getSource() == cancelButton) {
                        dialog.setVisible(false);
                    }
                    else if (e.getSource() == openDir) {
                        MiscUtil.openFile(Chatty.getPathCreate(PathType.IMAGE).toFile(), dialog);
                    }
                    else if (e.getSource() == scanDir) {
                        scanFiles();
                    }
                }
            };
            okButton.addActionListener(buttonAction);
            cancelButton.addActionListener(buttonAction);
            openDir.addActionListener(buttonAction);
            scanDir.addActionListener(buttonAction);
            
            dialog.pack();
        }
        
        private JPanel createFolderPanel() {
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBorder(BorderFactory.createTitledBorder(Language.getString("settings.usericons.imageSource")));
            GridBagConstraints gbc;
            
            gbc = GuiUtil.makeGbc(0, 0, 3, 1, GridBagConstraints.WEST);
            panel.add(new JLabel(Language.getString("settings.usericons.folderInfo")), gbc);
        
            gbc = GuiUtil.makeGbc(0, 1, 3, 1);
            JTextField path = new JTextField(Chatty.getPath(PathType.IMAGE).toString());
            path.setEditable(false);
            path.setPreferredSize(new Dimension(0, path.getPreferredSize().height));
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1;
            panel.add(path, gbc);
            
            gbc = GuiUtil.makeGbc(0, 2, 1, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1;
            panel.add(scanResult, gbc);
            
            GuiUtil.smallButtonInsets(scanDir);
            gbc = GuiUtil.makeGbc(1, 2, 1, 1);
            panel.add(scanDir, gbc);
            
            GuiUtil.smallButtonInsets(openDir);
            gbc = GuiUtil.makeGbc(2, 2, 1, 1);
            panel.add(openDir, gbc);

            return panel;
        }
        
        private JPanel createMainPanel() {
            JPanel panel = new JPanel(new GridBagLayout());
            
            GridBagConstraints gbc;
            
            panel.add(new JLabel(Language.getString("settings.usericons.type")), GuiUtil.makeGbc(0, 1, 1, 1));
            
            
            gbc = GuiUtil.makeGbc(1, 1, 2, 1, GridBagConstraints.WEST);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(type, gbc);
            
            panel.add(new JLabel(Language.getString("settings.usericons.idVersion")), GuiUtil.makeGbc(0, 2, 1, 1));
            gbc = GuiUtil.makeGbc(1, 2, 2, 1, GridBagConstraints.WEST);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(idVersion, gbc);

            panel.add(new JLabel(Language.getString("settings.usericons.restriction")), GuiUtil.makeGbc(0, 3, 1, 1));
            
            gbc = GuiUtil.makeGbc(1, 3, 2, 1, GridBagConstraints.WEST);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            //id.setColumns(14);
            panel.add(restriction, gbc);
            
            panel.add(new JLabel(Language.getString("settings.usericons.channel")), GuiUtil.makeGbc(0, 4, 1, 1));
            
            gbc = GuiUtil.makeGbc(1, 4, 2, 1, GridBagConstraints.WEST);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            //stream.setColumns(14);
            panel.add(stream, gbc);
            
            panel.add(new JLabel(Language.getString("settings.usericons.position")), GuiUtil.makeGbc(0, 5, 1, 1));
            
            gbc = GuiUtil.makeGbc(1, 5, 2, 1, GridBagConstraints.WEST);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(position, gbc);
            
            panel.add(new JLabel(Language.getString("settings.usericons.imageFile")), GuiUtil.makeGbc(0, 6, 1, 1));
            
            
            gbc = GuiUtil.makeGbc(1, 6, 2, 1, GridBagConstraints.WEST);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(fileName, gbc);

            panel.add(new JLabel(Language.getString("settings.usericons.preview")), GuiUtil.makeGbc(0, 7, 1, 1));
            
            gbc = GuiUtil.makeGbc(1, 7, 1, 1, GridBagConstraints.WEST);
            panel.add(preview, gbc);
            
            final JToggleButton sourceInfoButton = new JToggleButton(Language.getString("settings.usericons.imageFolder"));
            sourceInfoButton.addActionListener(new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    folderPanel.setVisible(sourceInfoButton.isSelected());
                    updateSize();
                }
            });
            GuiUtil.smallButtonInsets(sourceInfoButton);
            gbc = GuiUtil.makeGbc(2, 7, 1, 1);
            panel.add(sourceInfoButton, gbc);

            return panel;
        }
        
        private void update() {
            createIcon(true);
            updatePreview();
            updateOkButton();
        }
        
        private void createIcon(boolean preview) {
            String file = (String)fileName.getSettingValue();
            if (preview) {
                currentIcon = UsericonFactory.createCustomIcon(Type.UNDEFINED, null, null, file, null, null);
            } else if (type.getSettingValue() != null) {
                currentIcon = UsericonFactory.createCustomIcon(
                        type.getSettingValue(), idVersion.getSettingValue(),
                        restriction.getText(), file, stream.getText(),
                        position.getText());
            } else {
                currentIcon = null;
            }
        }
        
        private void updateOkButton() {
            okButton.setEnabled(currentIcon != null && type.getSettingValue() != null);
        }
        
        /**
         * Sets the icon preview and the text depending on the state of the
         * current icon.
         */
        private void updatePreview() {
            preview.setText(null);
            preview.setIcon(null);
            if (currentIcon == null) {
                preview.setText(Language.getString("settings.usericons.previewNoImage"));
            } else if (currentIcon.removeBadge) {
                preview.setText(Language.getString("settings.usericons.previewNoImage"));
            } else if (currentIcon.fileName.startsWith("$")) {
                preview.setText(Language.getString("settings.usericons.previewRefImage"));
//            } else if (currentIcon.image == null) {
//                preview.setText(ERROR_LOADING_IMAGE);
            } else {
                ImageIcon image = currentIcon.getIcon(1f, 0, (oldImage, newImage, sizeChanged) -> {
                    preview.repaint();
                }).getImageIcon();
                preview.setIcon(image);
                preview.setText(image.getIconWidth()+"x"+image.getIconHeight());
            }
            updateSize();
        }
        
        private void updateSize() {
            dialog.pack();
        }
        
        @Override
        public Usericon showEditor(Usericon preset, Component c, boolean edit, int column) {
            scanFiles();
            if (edit) {
                dialog.setTitle(Language.getString("settings.general.editItem"));
            } else {
                dialog.setTitle(Language.getString("settings.general.addItem"));
            }
            if (preset != null) {
                restriction.setText(preset.restriction);
                type.setSettingValue(preset.type);
                idVersion.setSettingValue(preset.getIdAndVersion());
                fileName.setSettingValue(preset.fileName);
                stream.setText(preset.channelRestriction);
                position.setText(preset.positionValue);
                currentIcon = preset;
            } else {
                restriction.setText(null);
                type.setSelectedIndex(0);
                idVersion.setSettingValue(null);
                // Must contain items to set to index 0, which it always should
                // due to <no image> and stuff
                fileName.setSelectedIndex(0);
                stream.setText(null);
                position.setText(null);
                currentIcon = null;
            }
            update();
            
            save = false;
            
            
            dialog.setLocationRelativeTo(c);
            dialog.setVisible(true);
            // Modal dialog, so blocks here and stuff can be changed via the GUI
            // until the dialog is closed
            
            if (save) {
                createIcon(false);
                return currentIcon;
            }
            return null;
        }
        
        private void scanFiles() {
            File file = Chatty.getPath(PathType.IMAGE).toFile();
            File[] files = file.listFiles(new ImageFilenameFilter());
            String resultText = "";
            
            Object selected = fileName.getSelectedItem();
            fileName.removeAllItems();
            fileName.add("", Language.getString("settings.usericons.noImageOption"));
            fileName.add("$default", "$default");
            
            if (files == null) {
                resultText = Language.getString("settings.sounds.scanError");
            }
            else {
                if (files.length == 0) {
                    resultText = Language.getString("settings.usericons.noFiles");
                } else {
                    resultText = Language.getString("settings.usericons.filesFound", files.length);
                }
                String[] fileNames = new String[files.length];
                for (int i = 0; i < files.length; i++) {
                    fileNames[i] = files[i].getName();
                }
                Arrays.sort(fileNames);
                for (String item : fileNames) {
                    fileName.add(item);
                }
            }
            fileName.setSelectedItem(selected);
            scanResult.setText(resultText);
        }
        
        public void setTwitchBadgeTypes(Set<String> types) {
            idVersion.clear();
            for (String type : types) {
                idVersion.add(type);
            }
        }
    }

    private static class ImageFilenameFilter implements FilenameFilter {

        @Override
        public boolean accept(File dir, String name) {
            if (name.endsWith(".png")) {
                return true;
            }
            return false;
        }
    }
    
}
