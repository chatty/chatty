
package chatty.gui.components.settings;

import chatty.gui.GuiUtil;
import chatty.gui.IgnoredMessages;
import chatty.lang.Language;
import chatty.util.StringUtil;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Collection;
import java.util.HashMap;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import static javax.swing.WindowConstants.HIDE_ON_CLOSE;

/**
 *
 * @author tduva
 */
public class IgnoreSettings extends SettingsPanel {
    
    private final ListSelector items;
    private final IgnoredUsers ignoredUsers;
    
    public IgnoreSettings(SettingsDialog d) {
        super(true);
        
        ignoredUsers = new IgnoredUsers(d);
        HighlightBlacklist blacklist = new HighlightBlacklist(d, "ignore", "ignoreBlacklist");
        
        JPanel base = addTitledPanel(Language.getString("settings.section.ignoreMessages"), 0, true);
        
        GridBagConstraints gbc;
        
        gbc = d.makeGbc(0,0,1,1);
        gbc.anchor = GridBagConstraints.WEST;
        JCheckBox ignoredEnabled = d.addSimpleBooleanSetting("ignoreEnabled");
        base.add(ignoredEnabled, gbc);
        
        //---------
        // Settings
        //---------
        
        gbc = d.makeGbc(2, 1, 1, 1, GridBagConstraints.EAST);
        gbc.weightx = 1;
        base.add(new JLabel(Language.getString("settings.ignore.hints")),
                gbc);
        
        final JCheckBox ignoreShowNotDialog = d.addSimpleBooleanSetting("ignoreShowNotDialog");
        
        HashMap<Long, String> modeDef = new HashMap<>();
        modeDef.put((long)IgnoredMessages.MODE_HIDE, Language.getString("settings.ignore.mode.hide"));
        modeDef.put((long)IgnoredMessages.MODE_COUNT, Language.getString("settings.ignore.mode.count"));
        modeDef.put((long)IgnoredMessages.MODE_COMPACT, Language.getString("settings.ignore.mode.names"));
        final ComboLongSetting mode = new ComboLongSetting(modeDef);
        mode.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                if (mode.getSettingValue() == IgnoredMessages.MODE_HIDE) {
                    ignoreShowNotDialog.setEnabled(false);
                } else if (mode.getSettingValue() == IgnoredMessages.MODE_COUNT) {
                    ignoreShowNotDialog.setEnabled(true);
                } else if (mode.getSettingValue() == IgnoredMessages.MODE_COMPACT) {
                    ignoreShowNotDialog.setEnabled(true);
                }
            }
        });
        d.addLongSetting("ignoreMode", mode);
        gbc = d.makeGbc(3, 1, 1, 1);
        gbc.insets = new Insets(0,12,2,5);
        gbc.anchor = GridBagConstraints.EAST;
        base.add(mode, gbc);
        
        gbc = d.makeGbc(0, 2, 4, 1, GridBagConstraints.EAST);
        gbc.insets = new Insets(0, 5, 4, 4);
        base.add(ignoreShowNotDialog, gbc);
        
        gbc = d.makeGbc(0, 1, 2, 1, GridBagConstraints.EAST);
        gbc.insets = new Insets(0,12,2,5);
        JCheckBox ignoreOwnText = d.addSimpleBooleanSetting("ignoreOwnText");
        base.add(ignoreOwnText, gbc);
        
        //----------
        // Main List
        //----------
        
        gbc = d.makeGbc(0, 3, 4, 1);
        gbc.insets = new Insets(5,10,5,5);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.weightx = 1;
        items = d.addListSetting("ignore", Language.getString("settings.listType.ignore"), 390, 160, true, true);
        items.setInfo(HighlightSettings.getMatchingHelp("ignore"));
        items.setInfoLinkLabelListener(d.getLinkLabelListener());
        items.setEditor(() -> {
            HighlighterTester tester = new HighlighterTester(d, false, "ignore");
            tester.setLinkLabelListener(d.getLinkLabelListener());
            tester.setAddToBlacklistListener(e -> {
                blacklist.addItem(e.getActionCommand());
            });
            return tester;
        });
        items.setDataFormatter(input -> input.trim());
        base.add(items, gbc);
        
        SettingsUtil.addSubsettings(ignoredEnabled, ignoreOwnText, items);
        
        //-------
        // Footer
        //-------
        
        JButton ignoredUsersButton = new JButton(Language.getString("settings.ignoredUsers.title"));
        GuiUtil.smallButtonInsets(ignoredUsersButton);
        ignoredUsersButton.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                ignoredUsers.show(IgnoreSettings.this);
            }
        });
        gbc = SettingsDialog.makeGbc(0, 4, 2, 1);
        gbc.insets = new Insets(1,10,5,5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        base.add(ignoredUsersButton, gbc);
        
        JButton blacklistButton = new JButton(Language.getString("settings.blacklist.ignore.title"));
        GuiUtil.smallButtonInsets(blacklistButton);
        blacklistButton.addActionListener(e -> {
            blacklist.show(this);
        });
        gbc = SettingsDialog.makeGbc(2, 4, 2, 1);
        gbc.insets = new Insets(1,5,5,30);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        base.add(blacklistButton, gbc);
    }
    
    public void selectItem(String item) {
        items.setSelected(item);
    }
    
    public void selectItems(Collection<String> selectItems) {
        items.setSelected(selectItems);
    }
    
    private static class IgnoredUsers extends LazyDialog {

        private final SettingsDialog d;
        private final ListSelector ignoredChat;
        private final ListSelector ignoredWhispers;
        private final JCheckBox hideIgnoredUsers;

        public IgnoredUsers(SettingsDialog d) {
            this.d = d;
            ignoredChat = d.addListSetting("ignoredUsers", Language.getString("settings.listType.ignoredUser"), 180, 250, false, true);
            ignoredWhispers = d.addListSetting("ignoredUsersWhisper", Language.getString("settings.listType.ignoredUserWhisper"), 180, 250, false, true);
            hideIgnoredUsers = d.addSimpleBooleanSetting("ignoredUsersHideInGUI");
        }

        @Override
        public JDialog createDialog() {
            return new Dialog();
        }

        private static final DataFormatter<String> FORMATTER = new DataFormatter<String>() {

            @Override
            public String format(String input) {
                return StringUtil.toLowerCase(input.replaceAll("\\s", ""));
            }
        };

        private class Dialog extends JDialog {

            private Dialog() {
                super(d);

                setDefaultCloseOperation(HIDE_ON_CLOSE);
                setTitle(Language.getString("settings.ignoredUsers.title"));
                setLayout(new GridBagLayout());

                GridBagConstraints gbc;

                gbc = d.makeGbc(0, 0, 1, 1);
                add(new JLabel(Language.getString("settings.ignoredUsers.chat")), gbc);

                gbc = d.makeGbc(1, 0, 1, 1);
                add(new JLabel(Language.getString("settings.ignoredUsers.whisper")), gbc);

                gbc = d.makeGbc(0, 1, 1, 1);
                gbc.fill = GridBagConstraints.BOTH;
                gbc.weightx = 0.5;
                gbc.weighty = 1;
                ignoredChat.setDataFormatter(FORMATTER);
                add(ignoredChat, gbc);

                gbc = d.makeGbc(1, 1, 1, 1);
                gbc.fill = GridBagConstraints.BOTH;
                gbc.weightx = 0.5;
                gbc.weighty = 1;
                ignoredWhispers.setDataFormatter(FORMATTER);
                add(ignoredWhispers, gbc);

                gbc = d.makeGbc(0, 2, 2, 1);
                add(new JLabel("<html><body style='width:260px;'>"
                        + Language.getString("settings.ignoredUsers.info")), gbc);

                gbc = d.makeGbc(0, 3, 2, 1);
                add(hideIgnoredUsers, gbc);

                JButton closeButton = new JButton(Language.getString("dialog.button.close"));
                closeButton.addActionListener(new ActionListener() {

                    @Override
                    public void actionPerformed(ActionEvent e) {
                        setVisible(false);
                    }
                });
                gbc = d.makeGbc(0, 5, 2, 1);
                gbc.fill = GridBagConstraints.HORIZONTAL;
                gbc.weightx = 1;
                gbc.insets = new Insets(5, 5, 5, 5);
                add(closeButton, gbc);

                pack();
                setMinimumSize(getPreferredSize());
            }

        }
    }

}