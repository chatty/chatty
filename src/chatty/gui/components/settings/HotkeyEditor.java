
package chatty.gui.components.settings;

import chatty.Chatty;
import chatty.gui.GuiUtil;
import static chatty.gui.components.settings.CommandSettings.showCommandInfoPopup;
import chatty.lang.Language;
import chatty.util.StringUtil;
import chatty.util.commands.CommandSyntaxHighlighter;
import chatty.util.commands.CustomCommand;
import chatty.util.hotkeys.Hotkey;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 *
 * @author tduva
 */
public class HotkeyEditor extends TableEditor<Hotkey> {
    
    private static final Set<String> RECOMMENDED_APPLICATION_ACTIONS =
            new HashSet<>(Arrays.asList(new String[]{"about"}));
    
    private static final Set<String> RECOMMENDED_GLOBAL_ACTIONS =
            new HashSet<>(Arrays.asList(new String[]{"dialog.toggleTransparency"}));

    private MyItemEditor itemEditor;
    public final MyTableModel data = new MyTableModel();
    private final Set<KeyStroke> conflictWarning = new HashSet<>();
    
    private Map<String, String> actions;
    private Map<String, String> descriptions;
    private boolean globalHotkeysAvailable;
    
    public HotkeyEditor(JDialog owner, Consumer<Hotkey> globalHotkeyCheck, TableEditorListener<Hotkey> tableListener) {
        super(SORTING_MODE_SORTED, false);
        setModel(data);
        setItemEditor(() -> {
            if (itemEditor == null) {
                itemEditor = new MyItemEditor(owner, k -> getExistingHotkey(k));
                itemEditor.setActions(actions);
                itemEditor.setDescriptions(descriptions);
                itemEditor.setGlobalHotkeysAvailable(globalHotkeysAvailable);
            }
            return itemEditor;
        });
        
        setFixedColumnWidth(2, 60);
        
        setTableEditorListener(new TableEditorListener<Hotkey>() {
            @Override
            public void itemAdded(Hotkey item) {
                updateConflicts();
                globalHotkeyCheck.accept(item);
                tableListener.itemAdded(item);
            }

            @Override
            public void itemRemoved(Hotkey item) {
                updateConflicts();
                tableListener.itemRemoved(item);
            }

            @Override
            public void itemEdited(Hotkey oldItem, Hotkey newItem) {
                updateConflicts();
                globalHotkeyCheck.accept(newItem);
                tableListener.itemEdited(oldItem, newItem);
            }

            @Override
            public void allItemsChanged(List<Hotkey> newItems) {
                updateConflicts();
                tableListener.allItemsChanged(newItems);
            }

            @Override
            public void itemsSet() {
                updateConflicts();
                tableListener.itemsSet();
            }

            @Override
            public void refreshData() {
                
            }
        });
    }
    
    public Hotkey getExistingHotkey(KeyStroke keyStroke) {
        for (int i = 0; i < data.getRowCount(); i++) {
            Hotkey hotkey = data.get(i);
            if (hotkey.keyStroke.equals(keyStroke)) {
                return hotkey;
            }
        }
        return null;
    }
    
    /**
     * Update the set of keys that appear more than once.
     */
    public void updateConflicts() {
        conflictWarning.clear();
        Set<KeyStroke> usedKeys = new HashSet<>();
        for (Hotkey hotkey : data.getData()) {
            if (usedKeys.contains(hotkey.keyStroke)) {
                conflictWarning.add(hotkey.keyStroke);
            }
            usedKeys.add(hotkey.keyStroke);
        }
        repaint();
    }
    
    /**
     * Updates with the current data.
     * 
     * @param actions The map (id->label) of current actions
     * @param descriptions
     * @param hotkeys The list of current hotkeys
     * @param globalHotkeysAvailable Whether global hotkeys are available
     */
    public void setData(Map<String, String> actions,
                        Map<String, String> descriptions,
                        List<Hotkey> hotkeys,
                        boolean globalHotkeysAvailable) {
        // Set actions first, so it's correctly sorted in the table
        data.setActions(actions);
        setData(hotkeys);
        if (itemEditor != null) {
            itemEditor.setActions(actions);
            itemEditor.setDescriptions(descriptions);
            itemEditor.setGlobalHotkeysAvailable(globalHotkeysAvailable);
        }
        else {
            this.actions = actions;
            this.descriptions = descriptions;
            this.globalHotkeysAvailable = globalHotkeysAvailable;
        }
    }
    
    public void addHotkey(Hotkey hotkey) {
        data.add(hotkey);
    }
    
    public void edit(String id) {
        for (int i = 0; i < data.getRowCount(); i++) {
            Hotkey hotkey = data.get(i);
            if (hotkey.actionId.equals(id)) {
                editItem(i);
                return;
            }
        }
        addItem(new Hotkey(id, null, Hotkey.Type.GLOBAL, null, 0));
    }

    /**
     * Data storage for the table.
     */
    private class MyTableModel extends ListTableModel<Hotkey> {
        
        private Map<String, String> actions = new HashMap<>();
        
        public MyTableModel() {
            super(new String[]{
                Language.getString("settings.hotkeys.column.action"),
                Language.getString("settings.hotkeys.column.hotkey"),
                Language.getString("settings.hotkeys.column.type")});
        }
        
        public void setActions(Map<String, String> actions) {
            this.actions = new HashMap<>(actions);
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Hotkey hotkey = get(rowIndex);
            if (columnIndex == 0) {
                String action = actions.get(hotkey.actionId);
                if (hotkey.custom != null && !hotkey.custom.isEmpty()) {
                    action += " ("+hotkey.custom+")";
                }
                return action;
            } else if (columnIndex == 1) {
                if (conflictWarning.contains(hotkey.keyStroke)) {
                    return get(rowIndex).getHotkeyText()+" "+Language.getString("settings.hotkeys.duplicate");
                }
                else {
                    return get(rowIndex).getHotkeyText();
                }
            } else {
                String typeName = Language.getStringNull("settings.hotkeys.type."+get(rowIndex).type.id);
                return typeName != null ? typeName : get(rowIndex).type.name;
            }
        }
        
        @Override
        public Class getColumnClass(int c) {
            return String.class;
        }
        
    }
    
    /**
     * The dialog to add/edit hotkeys. Lets you select an action and configure
     * a key combination.
     */
    public static class MyItemEditor implements TableEditor.ItemEditor<Hotkey> {
        
        private static final String GLOBAL_HOTKEY_WARNING_GENERAL = "<br />"
                                        + "<br />"
                                        + Language.getString("settings.hotkeys.globalWarning.once");
        
        private static final String GLOBAL_HOTKEY_WARNING_VERSION = "<html><body style='width:300px;'>"
                                        + Language.getString("settings.hotkeys.globalWarning.version")
                                        + GLOBAL_HOTKEY_WARNING_GENERAL;
        
        private static final String GLOBAL_HOTKEY_WARNING_ERROR = "<html><body style='width:300px;'>"
                                        + Language.getString("settings.hotkeys.globalWarning.error")
                                        + GLOBAL_HOTKEY_WARNING_GENERAL;
        
        private final JDialog dialog;
        private final ComboStringSetting actionId = new ComboStringSetting(new String[0]);
        private final JTextField custom = new JTextField();
        private final EditorStringSetting anonymousCustomCommand;
        private final JLabel description = new JLabel();
        private final HotkeyTextField hotkeyChooser;
        //private final JCheckBox global = new JCheckBox("Global");
        private final JLabel hotkeyInfo = new JLabel();
        private final LongTextField delay;
        private KeyStroke currentHotkey;
        private boolean globalHotkeysAvailable;
        private boolean globalHotkeysAvailableWarningShown;
        private final Function<KeyStroke, Hotkey> getExistingHotkey;
        private Map<String, String> actionNames;
        private Map<String, String> descriptions;
        private Hotkey preset;
        
        private final JRadioButton regular = new JRadioButton(Language.getString("settings.hotkeys.scope.regular"));
        private final JRadioButton applicationWide = new JRadioButton(Language.getString("settings.hotkeys.scope.application"));
        private final JRadioButton global = new JRadioButton(Language.getString("settings.hotkeys.scope.global"));
        private final JLabel scopeTip = new JLabel();
        
        private final JButton ok = new JButton(Language.getString("settings.general.done"));
        private final JButton cancel = new JButton(Language.getString("dialog.button.cancel"));
        
        public MyItemEditor(JDialog owner, Function<KeyStroke, Hotkey> getExistingHotkey) {
            this.getExistingHotkey = getExistingHotkey;
            delay = new LongTextField(4, true);
            
            hotkeyChooser = new HotkeyTextField(12, new HotkeyTextField.HotkeyEditListener() {

                @Override
                public void hotkeyChanged(KeyStroke newHotkey) {
                    currentHotkey = newHotkey;
                    updateButtons();
                }

                @Override
                public void hotkeyEntered(KeyStroke newHotkey) {
                    Hotkey hotkey = getHotkeyForKeyStroke(newHotkey);
                    if (hotkey != null && hotkey != preset) {
                        String action = actionNames.get(hotkey.actionId);
                        String message = Language.getString("settings.hotkeys.usedAlready", action);
                        hotkeyInfo.setText(message);
                        dialog.pack();
                        JOptionPane.showMessageDialog(dialog, Language.getString("settings.hotkeys.usedAlreadyInfo", action));
                    } else {
                        hotkeyInfo.setText(null);
                        dialog.pack();
                    }
                }
            });
            
            custom.getDocument().addDocumentListener(new DocumentListener() {

                @Override
                public void insertUpdate(DocumentEvent e) {
                    updateButtons();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    updateButtons();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    updateButtons();
                }
            });
            
            anonymousCustomCommand = new EditorStringSetting(owner, Language.getString("settings.hotkeys.anonCommand"), 10, false, false, "", new Editor.Tester() {

                @Override
                public String test(Window parent, Component component, int x, int y, String value) {
                    CustomCommand command = CustomCommand.parse(value);
                    showCommandInfoPopup(component, command);
                    return null;
                }
            });
            anonymousCustomCommand.setInfo(SettingConstants.HTML_PREFIX
                    +Language.getString("settings.hotkeys.anonCommand.info"));
            anonymousCustomCommand.setShowInfoByDefault(true);
            anonymousCustomCommand.setSettingValue("");
            anonymousCustomCommand.setChangeListener(e -> {
                updateButtons();
            });
            anonymousCustomCommand.setSyntaxHighlighter(new CommandSyntaxHighlighter());
            
            dialog = new JDialog(owner);
            dialog.setTitle(Language.getString("settings.general.editItem"));
            //hotkeyChooser.setEditable(false);
            dialog.setModal(true);
            
            ActionListener listener = new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (e.getSource() == ok) {
                        dialog.setVisible(false);
                    } else if (e.getSource() == cancel) {
                        currentHotkey = null;
                        dialog.setVisible(false);
                    } else if (e.getSource() == actionId) {
                        updateButtons();
                        updateDescription();
                    } else if (e.getSource() == global) {
                        checkForGlobalHotkeyWarning();
                    }
                }
            };
            ok.addActionListener(listener);
            cancel.addActionListener(listener);
            actionId.addActionListener(listener);
            global.addActionListener(listener);
            
            regular.setToolTipText(Language.getString("settings.hotkeys.scope.regular.tip"));
            applicationWide.setToolTipText(Language.getString("settings.hotkeys.scope.application.tip"));
            global.setToolTipText(Language.getString("settings.hotkeys.scope.global.tip"));

            // Hotkey scope selection radio buttons
            final ButtonGroup scopeSelection = new ButtonGroup();
            scopeSelection.add(regular);
            scopeSelection.add(applicationWide);
            scopeSelection.add(global);
            
            JPanel scopeSelectionPanel = new JPanel();
            ((FlowLayout)scopeSelectionPanel.getLayout()).setVgap(0);
            scopeSelectionPanel.add(regular);
            scopeSelectionPanel.add(applicationWide);
            scopeSelectionPanel.add(global);

            dialog.setLayout(new GridBagLayout());
            GridBagConstraints gbc;
            
            gbc = GuiUtil.makeGbc(0, 0, 1, 1);
            JLabel actionLabel = new JLabel(Language.getString("settings.hotkeys.action"));
            actionLabel.setLabelFor(actionId);
            dialog.add(actionLabel, gbc);
            
            gbc = GuiUtil.makeGbc(1, 0, 4, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.5;
            dialog.add(actionId, gbc);
            
            gbc = GuiUtil.makeGbc(1, 1, 4, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.5;
            dialog.add(custom, gbc);
            
            gbc = GuiUtil.makeGbc(1, 1, 4, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.5;
            dialog.add(anonymousCustomCommand, gbc);
            
            gbc = GuiUtil.makeGbc(1, 2, 4, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.5;
            dialog.add(description, gbc);
            
            gbc = GuiUtil.makeGbc(0, 3, 1, 1);
            JLabel hotkeyLabel = new JLabel(Language.getString("settings.hotkeys.hotkey"));
            hotkeyLabel.setLabelFor(hotkeyChooser);
            dialog.add(hotkeyLabel, gbc);
            
            gbc = GuiUtil.makeGbc(1, 3, 3, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.5;
            dialog.add(hotkeyChooser, gbc);

            gbc = GuiUtil.makeGbc(1, 4, 4, 1);
            gbc.anchor = GridBagConstraints.WEST;
            hotkeyInfo.setForeground(Color.red);
            gbc.insets = new Insets(-1, 5, 3, 5);
            dialog.add(hotkeyInfo, gbc);
            
            gbc = GuiUtil.makeGbc(1, 5, 3, 1);
            gbc.anchor = GridBagConstraints.WEST;
            dialog.add(scopeSelectionPanel, gbc);
            
            gbc = GuiUtil.makeGbc(1, 6, 3, 1);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.insets = new Insets(-1, 5, 7, 5);
            dialog.add(scopeTip, gbc);
            
            JLabel delayLabel = new JLabel(Language.getString("settings.hotkeys.delay"));
            delayLabel.setToolTipText(Language.getString("settings.hotkeys.delay.tip"));
            delayLabel.setLabelFor(delay);
            gbc = GuiUtil.makeGbc(0, 7, 1, 1);
            gbc.anchor = GridBagConstraints.WEST;
            dialog.add(delayLabel, gbc);
            
            gbc = GuiUtil.makeGbc(1, 7, 1, 1);
            gbc.anchor = GridBagConstraints.WEST;
            dialog.add(delay, gbc);
            
            gbc = GuiUtil.makeGbc(1, 8, 2, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.5;
            dialog.add(ok, gbc);
            
            gbc = GuiUtil.makeGbc(3, 8, 1, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.1;
            dialog.add(cancel, gbc);
            
            dialog.pack();
            dialog.setResizable(false);
        }
        
        @Override
        public Hotkey showEditor(Hotkey preset, Component c, boolean edit, int column) {
            this.preset = preset;
            
            // Set title
            if (edit) {
                dialog.setTitle(Language.getString("settings.hotkeys.editTitle"));
            } else {
                dialog.setTitle(Language.getString("settings.hotkeys.addTitle"));
            }
            dialog.setLocationRelativeTo(c);
            
            // Initialize fields with preset values
            if (preset != null) {
                actionId.setSettingValue(preset.actionId);
                hotkeyChooser.setHotkey(preset.keyStroke);
                setCustom(preset.custom);
                delay.setText(""+preset.delay);
                setHotkeyType(preset.type);
            } else {
                actionId.setSettingValue(null);
                hotkeyChooser.setHotkey(null);
                setCustom("");
                delay.setText("0");
                setHotkeyType(null);
            }
            
            // Fixed action mode
            if (!actionId.isEnabled()) {
                dialog.setTitle(dialog.getTitle()+": "+actionId.getSelectedItem());
            }
            
            // Update other stuff
            hotkeyInfo.setText(null);
            dialog.pack();
            updateButtons();
            
            // Wait for dialog to close
            dialog.setVisible(true);
            
            // Create and return new Hotkey, or null if canceled
            if (actionId.getSettingValue() != null && currentHotkey != null) {
                String action = actionId.getSettingValue();
                return new Hotkey(action, currentHotkey, getHotkeyType(),
                        getCustom(), getDelay());
            }
            return null;
        }
        
        private boolean isAnonCommand() {
            return "custom.anonCommand".equals(actionId.getSettingValue());
        }
        
        private void setCustom(String text) {
            if (isAnonCommand()) {
                anonymousCustomCommand.setSettingValue(text);
                custom.setText("");
            }
            else {
                anonymousCustomCommand.setSettingValue("");
                custom.setText(text);
            }
        }
        
        private String getCustom() {
            if (isAnonCommand()) {
                return anonymousCustomCommand.getSettingValue();
            }
            return custom.getText();
        }
        
        private int getDelay() {
            try {
                return Integer.parseInt(delay.getText());
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
        
        private void setHotkeyType(Hotkey.Type type) {
            if (type == Hotkey.Type.APPLICATION) {
                applicationWide.setSelected(true);
            } else if (type == Hotkey.Type.GLOBAL) {
                global.setSelected(true);
            } else {
                // This by default if no proper value is set
                regular.setSelected(true);
            }
        }
        
        public Hotkey.Type getHotkeyType() {
            if (applicationWide.isSelected()) {
                return Hotkey.Type.APPLICATION;
            } else if (global.isSelected()) {
                return Hotkey.Type.GLOBAL;
            }
            return Hotkey.Type.REGULAR;
        }
        
        private void updateButtons() {
            String action = actionId.getSettingValue();
            
            // Custom input field
            boolean customEnabled = action != null && (action.startsWith("custom.") || action.equals("tabs.switch"));
            boolean anonCustom = isAnonCommand();
            custom.setEnabled(customEnabled);
            custom.setEditable(customEnabled);
            custom.setVisible(!anonCustom);
            anonymousCustomCommand.setVisible(anonCustom);
            
            // Scope tip
            if (action != null
                    && RECOMMENDED_GLOBAL_ACTIONS.contains(action)) {
                scopeTip.setVisible(true);
                scopeTip.setText(Language.getString("settings.hotkeys.recommendGlobal"));
            }
            else if (action != null
                    && (action.startsWith("dialog.") || RECOMMENDED_APPLICATION_ACTIONS.contains(action))) {
                scopeTip.setVisible(true);
                scopeTip.setText(Language.getString("settings.hotkeys.recommendApplication"));
            }
            else {
                scopeTip.setVisible(false);
            }
            dialog.pack();
            
            // Button state
            boolean enabled = actionId.getSettingValue() != null && currentHotkey != null
                    && (!customEnabled || !getCustom().isEmpty());
            ok.setEnabled(enabled);
        }
        
        private void updateDescription() {
            if (descriptions == null) {
                return;
            }
            String text = descriptions.get(actionId.getSettingValue());
            description.setVisible(!StringUtil.isNullOrEmpty(text));
            if (text != null) {
                description.setText(SettingConstants.HTML_PREFIX+text);
            }
            GuiUtil.packKeepCenter(dialog);
        }
        
        private void checkForGlobalHotkeyWarning() {
            if (global.isSelected() && !globalHotkeysAvailable
                    && !globalHotkeysAvailableWarningShown) {
                JOptionPane.showMessageDialog(dialog,
                        Chatty.HOTKEY ? GLOBAL_HOTKEY_WARNING_ERROR
                        : GLOBAL_HOTKEY_WARNING_VERSION,
                        Language.getString("settings.hotkeys.globalWarning.title"),
                        JOptionPane.WARNING_MESSAGE);
                globalHotkeysAvailableWarningShown = true;
            }
        }
        
        public void setFixedAction() {
            actionId.setEnabled(false);
        }
        
        public void setActions(Map<String, String> actions) {
            actionId.clear();
            if (actions.size() > 1) {
                actionId.add((String)null, Language.getString("settings.hotkeys.selectAction"));
            }
            actionId.addData(actions);
            this.actionNames = actions;
            dialog.pack();
        }
        
        public void setDescriptions(Map<String, String> descriptions) {
            this.descriptions = descriptions;
            updateDescription();
        }
        
        public void setGlobalHotkeysAvailable(boolean available) {
            this.globalHotkeysAvailable = available;
        }
        
        private Hotkey getHotkeyForKeyStroke(KeyStroke keyStroke) {
            return getExistingHotkey.apply(keyStroke);
        }
        
    }
    
}