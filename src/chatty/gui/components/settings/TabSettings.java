
package chatty.gui.components.settings;

import chatty.gui.Channels;
import chatty.gui.GuiUtil;
import chatty.lang.Language;
import chatty.util.colors.HtmlColors;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.RowSorter.SortKey;
import javax.swing.SortOrder;
import javax.swing.table.DefaultTableCellRenderer;

/**
 *
 * @author tduva
 */
public class TabSettings extends SettingsPanel {
    
    public TabSettings(final SettingsDialog d) {
        
        JPanel main = addTitledPanel(Language.getString("settings.section.tabs"), 0);
        JPanel infoPanel = addTitledPanel(Language.getString("settings.section.tabInfo"), 1);
        JPanel popout = addTitledPanel(Language.getString("settings.section.popout"), 2);
        
        //==========================
        // Main Settings
        //==========================
        JTabbedPane mainTabs = new JTabbedPane();
        
        GridBagConstraints gbc;
        
        gbc = SettingsDialog.makeGbc(0, 0, 1, 1, GridBagConstraints.WEST);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1;
        main.add(mainTabs, gbc);
        
        JPanel mainPanel = new JPanel(new GridBagLayout());
        JPanel layoutPanel = new JPanel(new GridBagLayout());
        JPanel orderPanel = new JPanel(new GridBagLayout());
        
        mainTabs.addTab(Language.getString("settings.tabs.tab.behavior"), SettingsUtil.topAlign(mainPanel, 20));
        mainTabs.addTab(Language.getString("settings.tabs.tab.layout"), SettingsUtil.topAlign(layoutPanel, 20));
        mainTabs.addTab(Language.getString("settings.tabs.tab.order"), SettingsUtil.topAlign(orderPanel, 20));
        
        //--------------------------
        // Tabs Order
        //--------------------------
        orderPanel.add(new JLabel(Language.getString("settings.tabs.order")), d.makeGbc(0, 0, 1, 1, GridBagConstraints.WEST));
        Map<String, String> options = new HashMap<>();
        options.put("normal", Language.getString("settings.tabs.option.normal"));
        options.put("alphabetical", Language.getString("settings.tabs.option.alphabetical"));
        orderPanel.add(
                d.addComboStringSetting("tabOrder", 1, false, options),
                d.makeGbc(1, 0, 3, 1, GridBagConstraints.WEST)
        );
        
        TabsPos tabsPos = new TabsPos(d);
        
        TabsPrefixPos channelPrefix = new TabsPrefixPos(d, "#", tabsPos.getSetting());
        TabsPrefixPos whisperPrefix = new TabsPrefixPos(d, "$", tabsPos.getSetting());
        TabsPrefixPos dialogsPrefix = new TabsPrefixPos(d, "-", tabsPos.getSetting());
        TabsPrefixPos customTabsPrefix = new TabsPrefixPos(d, "'", tabsPos.getSetting());
        
        SettingsUtil.addLabeledComponent(orderPanel, "settings.tabsOrder.channel", 0, 1, 3, GridBagConstraints.WEST, channelPrefix);
        SettingsUtil.addLabeledComponent(orderPanel, "settings.tabsOrder.whisper", 0, 2, 3, GridBagConstraints.WEST, whisperPrefix);
        SettingsUtil.addLabeledComponent(orderPanel, "settings.tabsOrder.dialogs", 0, 3, 3, GridBagConstraints.WEST, dialogsPrefix);
        SettingsUtil.addLabeledComponent(orderPanel, "settings.tabsOrder.customTabs", 0, 4, 3, GridBagConstraints.WEST, customTabsPrefix);
        
        JButton tabsPosButton = new JButton(Language.getString("settings.tabsPos.title"));
        GuiUtil.smallButtonInsets(tabsPosButton);
        tabsPosButton.addActionListener(e -> {
            tabsPos.show(TabSettings.this);
        });
        
        tabsPos.setChangeListener(data -> {
            channelPrefix.update(data);
            whisperPrefix.update(data);
            dialogsPrefix.update(data);
            customTabsPrefix.update(data);
        });
        
        orderPanel.add(tabsPosButton,
                SettingsDialog.makeGbc(0, 5, 1, 1, GridBagConstraints.WEST));
        
        orderPanel.add(d.addSimpleBooleanSetting("tabsAutoSort"),
                SettingsDialog.makeGbc(0, 6, 2, 1, GridBagConstraints.WEST));
        
        orderPanel.add(new JLabel(SettingConstants.HTML_PREFIX+Language.getString("settings.tabsOrder.info")),
                SettingsDialog.makeGbc(0, 10, 2, 1, GridBagConstraints.CENTER));
        
        //--------------------------
        // Open Tabs
        //--------------------------
        mainPanel.add(SettingsUtil.createLabel("settings.string.tabsOpen"),
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.WEST));

        mainPanel.add(d.addComboStringSetting("tabsOpen", false, "main", "active", "active2", "activeChan"),
                d.makeGbc(1, 1, 3, 1, GridBagConstraints.WEST));
        
        mainPanel.add(d.addSimpleBooleanSetting("tabsCloseMMB"),
                d.makeGbc(0, 2, 2, 1, GridBagConstraints.WEST));
        
        mainPanel.add(d.addSimpleBooleanSetting("tabsCloseSwitchToPrev"),
                d.makeGbc(0, 3, 2, 1, GridBagConstraints.WEST));
        
        //--------------------------
        // Tabs Location
        //--------------------------
        Map<String, String> tabPlacementOptions = new HashMap<>();
        tabPlacementOptions.put("top", Language.getString("settings.tabs.option.top"));
        tabPlacementOptions.put("left", Language.getString("settings.tabs.option.left"));
        tabPlacementOptions.put("bottom", Language.getString("settings.tabs.option.bottom"));
        tabPlacementOptions.put("right", Language.getString("settings.tabs.option.right"));
        ComboStringSetting tabPlacementSetting = new ComboStringSetting(tabPlacementOptions);
        d.addStringSetting("tabsPlacement", tabPlacementSetting);
        layoutPanel.add(new JLabel(Language.getString("settings.tabs.placement")),
                d.makeGbc(0, 3, 1, 1, GridBagConstraints.WEST));
        layoutPanel.add(tabPlacementSetting,
                d.makeGbc(1, 3, 3, 1, GridBagConstraints.WEST)
        );
        
        //-------------
        // Tabs Layout
        //-------------
        Map<String, String> tabLayoutOptions = new HashMap<>();
        tabLayoutOptions.put("wrap", Language.getString("settings.tabs.option.wrap"));
        tabLayoutOptions.put("scroll",  Language.getString("settings.tabs.option.scroll"));
        ComboStringSetting tabLayoutSetting = new ComboStringSetting(tabLayoutOptions);
        d.addStringSetting("tabsLayout", tabLayoutSetting);
        layoutPanel.add(new JLabel(Language.getString("settings.tabs.layout")),
                d.makeGbc(0, 4, 1, 1, GridBagConstraints.WEST));
        layoutPanel.add(tabLayoutSetting,
                d.makeGbc(1, 4, 3, 1, GridBagConstraints.WEST));
        
        SettingsUtil.addLabeledComponent(layoutPanel, "tabsMaxWidth", 0, 5, 3, GridBagConstraints.WEST,
                d.addSimpleLongSetting("tabsMaxWidth", 3, true));
        
        layoutPanel.add(d.addSimpleBooleanSetting("tabsHideIfSingle"),
                d.makeGbc(0, 6, 3, 1));
        
        //--------------------------
        // Close Empty Tab Panes
        //--------------------------
        mainPanel.add(d.addSimpleBooleanSetting("tabsCloseEmpty"),
                SettingsDialog.makeGbc(0, 6, 4, 1, GridBagConstraints.WEST));
        
        //----------------
        // Tabs Scrolling
        //----------------
        JCheckBox scroll = d.addSimpleBooleanSetting("tabsMwheelScrolling");
        JCheckBox scroll2 = d.addSimpleBooleanSetting("tabsMwheelScrollingAnywhere");
        mainPanel.add(scroll,
                d.makeGbc(0, 7, 4, 1, GridBagConstraints.WEST));
        gbc = d.makeGbcSub(0, 8, 4, 1, GridBagConstraints.NORTHWEST);
        mainPanel.add(scroll2,
                gbc);

        SettingsUtil.addSubsettings(scroll, scroll2);

        //==========================
        // Tab Info
        //==========================
        JTabbedPane infoPanelTabs = new JTabbedPane();
        infoPanelTabs.addTab(Language.getString("settings.tabInfo.tab.live"), new TabInfoOptions("tabsLive", d));
        infoPanelTabs.addTab(Language.getString("settings.tabInfo.tab.status"), new TabInfoOptions("tabsStatus", d));
        infoPanelTabs.addTab(Language.getString("settings.tabInfo.tab.message"), new TabInfoOptions("tabsMessage", d));
        infoPanelTabs.addTab(Language.getString("settings.tabInfo.tab.highlight"), new TabInfoOptions("tabsHighlight", d));
        infoPanelTabs.addTab(Language.getString("settings.tabInfo.tab.active"), new TabInfoOptions("tabsActive", d));
        
        gbc = SettingsDialog.makeGbc(0, 0, 1, 1, GridBagConstraints.WEST);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1;
        infoPanel.add(infoPanelTabs, gbc);
        
        infoPanel.add(d.addSimpleBooleanSetting("tabsChanTitles"), SettingsDialog.makeGbc(0, 1, 1, 1, GridBagConstraints.WEST));
        
        //==========================
        // Popout
        //==========================
        popout.add(d.addSimpleBooleanSetting("popoutSaveAttributes"),
                d.makeGbc(0,0,1,1));
        popout.add(d.addSimpleBooleanSetting("popoutCloseLastChannel"),
                d.makeGbc(1, 0, 1, 1));
        
        popout.add(SettingsUtil.createLabel("tabsPopoutDrag"),
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.WEST));
        
        popout.add(d.addComboLongSetting("tabsPopoutDrag", new int[]{0,1,2}),
                d.makeGbc(1, 1, 1, 1, GridBagConstraints.WEST));
        
        popout.add(SettingsUtil.createLabel("popoutClose"),
                d.makeGbc(0, 2, 1, 1, GridBagConstraints.WEST));
        
        popout.add(d.addComboStringSetting("popoutClose", false, "ask", "close", "move"),
                d.makeGbc(1, 2, 1, 1, GridBagConstraints.WEST));
        
        popout.add(new JLabel(Language.getString("popoutClose.keyTip")),
                d.makeGbc(0, 3, 2, 1, GridBagConstraints.WEST));
    }
    
    private static class TabInfoOptions extends JPanel implements LongSetting {
        
        private final Map<Integer, JCheckBox> options = new HashMap<>();
        private final ColorSetting customColor;
        
        TabInfoOptions(String settingName, SettingsDialog settings) {
            settings.addLongSetting(settingName, this);
            setLayout(new GridBagLayout());
            add(makeOption(Channels.DockChannelContainer.BOLD, "bold"),
                    SettingsDialog.makeGbc(0, 1, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.ITALIC, "italic"),
                    SettingsDialog.makeGbc(1, 1, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.COLOR1, "color1"),
                    SettingsDialog.makeGbc(0, 2, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.COLOR2, "color2"),
                    SettingsDialog.makeGbc(1, 2, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.ASTERISK, "asterisk"),
                    SettingsDialog.makeGbc(1, 0, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.DOT1, "dot1"),
                    SettingsDialog.makeGbc(2, 1, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.DOT2, "dot2"),
                    SettingsDialog.makeGbc(2, 2, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.LINE, "line"),
                    SettingsDialog.makeGbc(0, 0, 1, 1, GridBagConstraints.WEST));
            add(makeOption(Channels.DockChannelContainer.CUSTOM_COLOR, "customColor"),
                    SettingsDialog.makeGbc(0, 3, 2, 1, GridBagConstraints.WEST));
            customColor = new ColorSetting(ColorSetting.FOREGROUND, null, Language.getString("settings.tabs.customColorName"), " ", () -> new ColorChooser(settings));
            customColor.setUseBaseColor(false);
            add(customColor,
                    SettingsDialog.makeGbc(2, 3, 1, 1, GridBagConstraints.WEST));
            update();
        }
        
        private JCheckBox makeOption(int option, String labelKey) {
            String text = Language.getString("settings.tabs."+labelKey);
            String tip = Language.getString("settings.tabs."+labelKey + ".tip", false);
            JCheckBox check = new JCheckBox(text);
            check.setToolTipText(SettingsUtil.addTooltipLinebreaks(tip));
            check.addItemListener(e -> update());
            options.put(option, check);
            return check;
        }
        
        private final Set<Integer> COLOR_OPTIONS = new HashSet<>(Arrays.asList(new Integer[]{
            Channels.DockChannelContainer.COLOR1,
            Channels.DockChannelContainer.COLOR2,
            Channels.DockChannelContainer.DOT1,
            Channels.DockChannelContainer.DOT2,
            Channels.DockChannelContainer.LINE
        }));
        
        private void update() {
            boolean colorSettingSelected = false;
            String colorLabel = null;
            for (Integer option : options.keySet()) {
                if (COLOR_OPTIONS.contains(option)) {
                    JCheckBox check = options.get(option);
                    if (check.isSelected()) {
                        colorSettingSelected = true;
                        if (colorLabel != null) {
                            colorLabel = Language.getString("settings.tabs.customColorSeveral");
                        }
                        else {
                            colorLabel = check.getText();
                        }
                    }
                }
            }
            JCheckBox customColorCheck = options.get(Channels.DockChannelContainer.CUSTOM_COLOR);
            customColorCheck.setEnabled(colorSettingSelected);
            customColor.setEnabled(customColorCheck.isEnabled() && customColorCheck.isSelected());
            customColor.setPreviewText(customColor.isEnabled() ? colorLabel : "");
        }

        @Override
        public Long getSettingValue() {
            long result = 0;
            for (Map.Entry<Integer, JCheckBox> entry : options.entrySet()) {
                if (entry.getValue().isSelected()) {
                    result = result | entry.getKey();
                }
            }
            result = Channels.DockChannelContainer.encodeColor(
                    customColor.getSettingValueAsColor(),
                    result,
                    Channels.DockChannelContainer.CUSTOM_COLOR_START_BIT);
            return result;
        }

        @Override
        public Long getSettingValue(Long def) {
            return getSettingValue();
        }

        @Override
        public void setSettingValue(Long setting) {
            for (Map.Entry<Integer, JCheckBox> entry : options.entrySet()) {
                entry.getValue().setSelected((setting & entry.getKey()) != 0);
            }
            Color color = Channels.DockChannelContainer.decodeColor(
                    setting,
                    Channels.DockChannelContainer.CUSTOM_COLOR_START_BIT);
            customColor.setSettingValue(HtmlColors.getNamedColorString(color));
        }

    }
        
    private static class TabsPrefixPos extends JPanel {
        
        private final SettingsDialog d;
        private final ComboLongSetting setting;
        private final String prefix;
        
        private TabsPrefixPos(SettingsDialog d, String prefix, MapSetting<String, Long> mapSetting) {
            setLayout(new FlowLayout(FlowLayout.LEFT, 0, 0));
            this.d = d;
            this.prefix = prefix;
            Map<Long, String> items = new HashMap<>();
            items.put((long)-1, Language.getString("settings.tabsOrder.pos.before"));
            items.put((long)0, Language.getString("settings.tabsOrder.pos.default"));
            items.put((long)1, Language.getString("settings.tabsOrder.pos.after"));
            setting = new ComboLongSetting(items);
            setting.addItemListener(e -> {
                Map<String, Long> data = mapSetting.getSettingValue();
                Long pos = setting.getSettingValue((long)0);
                if (!pos.equals(data.get(prefix))
                        && (pos != 0 || data.containsKey(prefix))) {
                    // Only trigger update if necessary
                    data.put(prefix, pos);
                    mapSetting.setSettingValue(data);
                }
            });
            
            add(setting);
        }
        
        public void update(Map<String, Long> items) {
            setting.setSettingValue(items.getOrDefault(prefix, (long)0));
        }
        
    }
    
    private static class TabsPos extends LazyDialog {
        
        private static final String INFO = SettingConstants.HTML_PREFIX+SettingsUtil.getInfo("info-tabs_order.html", null);
        
        private final SettingsDialog d;
        private final SimpleTableEditor<Long> editor;
        private Consumer<Map<String, Long>> changeListener;
        
        private TabsPos(SettingsDialog d) {
            this.d = d;
            this.editor = d.addLongMapSetting("tabsPos", 300, 200,
                    Language.getString("settings.tabsPos.column.tab"),
                    Language.getString("settings.tabsPos.column.position"));
            editor.setValueFilter("[^0-9-]");
            // Listener must not be lazy init so it's there when data is loaded
            editor.setTableEditorListener(new TableEditor.TableEditorListener<SimpleTableEditor.MapItem<Long>>() {
                @Override
                public void itemAdded(SimpleTableEditor.MapItem<Long> item) {
                    informChangeListener(editor.getSettingValue());
                }

                @Override
                public void itemRemoved(SimpleTableEditor.MapItem<Long> item) {
                    informChangeListener(editor.getSettingValue());
                }

                @Override
                public void itemEdited(SimpleTableEditor.MapItem<Long> oldItem, SimpleTableEditor.MapItem<Long> newItem) {
                    informChangeListener(editor.getSettingValue());
                }

                @Override
                public void allItemsChanged(List<SimpleTableEditor.MapItem<Long>> newItems) {
                    informChangeListener(editor.getSettingValue());
                }

                @Override
                public void refreshData() {
                }

                @Override
                public void itemsSet() {
                    informChangeListener(editor.getSettingValue());
                }
            });
        }
        
        @Override
        public JDialog createDialog() {
            return new Dialog();
        }
        
        private class Dialog extends JDialog {

            private Dialog() {
                super(d);
                setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
                setLayout(new GridBagLayout());
                setTitle(Language.getString("settings.tabsPos.title"));

                GridBagConstraints gbc;

                gbc = d.makeGbc(0, 0, 1, 1);
                add(new JLabel(INFO), gbc);

                gbc = d.makeGbc(0, 1, 1, 1);
                gbc.fill = GridBagConstraints.BOTH;
                gbc.weightx = 1;
                gbc.weighty = 1;
                editor.setRendererForColumn(0, new TabsPosRenderer());
                editor.setRendererForColumn(1, new TabsPosRenderer());
                editor.getSorter().setSortKeys(Arrays.asList(new SortKey[]{
                    new SortKey(1, SortOrder.ASCENDING),
                    new SortKey(0, SortOrder.ASCENDING)}));
                add(editor, gbc);

                gbc = d.makeGbc(0, 2, 1, 1);
                gbc.fill = GridBagConstraints.BOTH;
                gbc.weightx = 1;
                JButton closeButton = new JButton(Language.getString("dialog.button.close"));
                add(closeButton, gbc);
                closeButton.addActionListener(e -> {
                    setVisible(false);
                });

                pack();
                setMinimumSize(getPreferredSize());
            }
        }
        
        private void informChangeListener(Map<String, Long> items) {
            if (changeListener != null) {
                changeListener.accept(items);
            }
        }
        
        public void setChangeListener(Consumer<Map<String, Long>> listener) {
            this.changeListener = listener;
        }

        private MapSetting<String, Long> getSetting() {
            return editor;
        }
        
    }
    
    private static class TabsPosRenderer extends DefaultTableCellRenderer {
        
        @Override
        public void setValue(Object value) {
            if (value == null) {
                setText(null);
                return;
            }
            if (value instanceof String) {
                setText(tabPosLabel((String) value));
            }
            else if (Objects.equals(value, (long)0)) {
                setText(Language.getString("settings.tabsPos.defaultValue"));
            }
            else {
                setText(String.valueOf(value));
            }
        }
        
    }
    
    public static String tabPosLabel(String value) {
        if (value.equals("-")) {
            return String.format("%s (-)",
                    Language.getString("settings.tabsOrder.dialogs").replaceAll("[:：]", ""));
        }
        else if (value.equals("#")) {
            return String.format("%s (#)",
                    Language.getString("settings.tabsOrder.channel").replaceAll("[:：]", ""));
        }
        else if (value.equals("$")) {
            return String.format("%s ($)",
                    Language.getString("settings.tabsOrder.whisper").replaceAll("[:：]", ""));
        }
        else if (value.equals("'")) {
            return String.format("%s (')",
                    Language.getString("settings.tabsOrder.customTabs").replaceAll("[:：]", ""));
        }
        else if (value.equals(Channels.DEFAULT_CHANNEL_ID)) {
            return Language.getString("settings.tabsPos.noChannelTab", Language.getString("tabs.noChannel"));
        }
        return value;
    }
    
}
