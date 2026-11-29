
package chatty.gui.components.settings;

import chatty.gui.GuiUtil;
import chatty.gui.components.LinkLabel;
import chatty.lang.Language;
import java.awt.GridBagConstraints;
import static java.awt.GridBagConstraints.WEST;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 *
 * @author tduva
 */
public class ChatSettings extends SettingsPanel {
    
    private static final String PAUSE_CHAT_INFO = "<html><body style='width:310px'>"
            + Language.getString("settings.pauseChat.info");
    
    public ChatSettings(SettingsDialog d) {
        
        JPanel main = addTitledPanel(Language.getString("settings.section.chatSettings"), 0, true);
        GridBagConstraints gbc;
        
        JPanel autoScrollPanel = new JPanel();
        autoScrollPanel.add(d.addSimpleBooleanSetting("autoScroll"));
        autoScrollPanel.add(d.addSimpleLongSetting("autoScrollTimeout", 3, true));
        autoScrollPanel.add(new JLabel(Language.getString("settings.autoScroll.seconds")));

        gbc = d.makeGbc(0, 0, 3, 1, GridBagConstraints.WEST);
        gbc.insets = new Insets(4,1,0,5);
        main.add(autoScrollPanel, gbc);
        
        SettingsUtil.addLabeledComponent(main, "bufferSize", 0, 4, 1, WEST, d.addSimpleLongSetting("bufferSize", 3, true));
        
        BufferSizes bufferSizes = new BufferSizes(d);
        JButton bufferSizesButton = new JButton(Language.getString("settings.bufferSizes.button"));
        GuiUtil.smallButtonInsets(bufferSizesButton);
        bufferSizesButton.addActionListener(e -> {
            bufferSizes.setLocationRelativeTo(ChatSettings.this);
            bufferSizes.setVisible(true);
        });
        
        gbc = d.makeGbc(2, 4, 1, 1, GridBagConstraints.WEST);
        main.add(bufferSizesButton,
                gbc);
        
        gbc = d.makeGbc(0, 6, 3, 1, GridBagConstraints.WEST);
        main.add(d.addSimpleBooleanSetting("showImageTooltips"), gbc);
        
        gbc = d.makeGbcSub(0, 7, 3, 1, GridBagConstraints.WEST);
        main.add(d.addSimpleBooleanSetting("showTooltipImages"), gbc);
        
        gbc = SettingsDialog.makeGbc(0, 8, 3, 1, GridBagConstraints.WEST);
        main.add(d.addSimpleBooleanSetting("mentionReplyRestricted"), gbc);
        
        gbc = SettingsDialog.makeGbc(0, 9, 3, 1, GridBagConstraints.WEST);
        main.add(d.addSimpleBooleanSetting("chatInsertTop"), gbc);
        
        JPanel pauseChat = addTitledPanel(Language.getString("settings.section.pauseChat"), 1);
        
        gbc = d.makeGbc(0, 0, 3, 1);
        gbc.insets.bottom += 1;
        pauseChat.add(new JLabel(PAUSE_CHAT_INFO),
                gbc);
        
        final JCheckBox pause = d.addSimpleBooleanSetting("pauseChatOnMouseMove");
        /**
         * Select by default so loading the settings will trigger the
         * ItemListener to disable the other setting if set to false.
         */
        pause.setSelected(true);
        pauseChat.add(pause,
                d.makeGbc(0, 1, 3, 1, GridBagConstraints.WEST));
        
        
        final JCheckBox ctrl = d.addSimpleBooleanSetting("pauseChatOnMouseMoveCtrlRequired");
        gbc = d.makeGbc(0, 2, 3, 1, GridBagConstraints.WEST);
        gbc.insets.left += 10;
        gbc.insets.top -= 4;
        pauseChat.add(ctrl,
                gbc);
        
        /**
         * Enable/disable Ctrl Required setting based on whether pausing on
         * mouseover is enabled at all.
         */
        pause.addItemListener(new ItemListener() {

            @Override
            public void itemStateChanged(ItemEvent e) {
                ctrl.setEnabled(pause.isSelected());
            }
        });
        
        JPanel commandPanel = new JPanel(new GridBagLayout());
        
        Map<String, String> commandsDef = new LinkedHashMap<>();
        commandsDef.put("commandOnCtrlClick", Language.getString("settings.label.commandOnCtrlClick"));
        commandsDef.put("commandOnMiddleClick", Language.getString("settings.label.commandOnMiddleClick"));
        commandsDef.put("commandOnCtrlMiddleClick", Language.getString("settings.label.commandOnCtrlMiddleClick"));
        int commandY = 0;
        
        for (Map.Entry<String, String> entry : commandsDef.entrySet()) {
            commandPanel.add(new JLabel(entry.getValue()),
                    d.makeGbc(0, commandY, 1, 1, GridBagConstraints.WEST));

            Map<String, String> commandChoices = new HashMap<>();
            commandChoices.put("", Language.getString("settings.general.off"));
            commandChoices.put("/timeout", Language.getString("settings.userCommand.option.timeout"));
            commandChoices.put("/ban", Language.getString("settings.userCommand.option.ban"));
            commandChoices.put("/delete $$(msg-id)", Language.getString("settings.userCommand.option.delete"));
            ComboStringSetting commandOnCtrlClick = d.addComboStringSetting(entry.getKey(), 100, true, commandChoices);
            gbc = d.makeGbc(0, commandY+1, 1, 1);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            commandPanel.add(commandOnCtrlClick, gbc);
            
            commandY += 2;
        }
        
        gbc = d.makeGbc(0, commandY, 1, 1);
        commandPanel.add(new LinkLabel(SettingConstants.HTML_PREFIX
                + Language.getString("settings.userCommand.info"),
                d.getLinkLabelListener()), gbc);
        
        gbc = d.makeGbc(0, 3, 3, 1, GridBagConstraints.WEST);
        gbc.insets = new Insets(0, 0, 0, 0);
        pauseChat.add(commandPanel, gbc);
    }
    
    private static class BufferSizes extends JDialog {
        
        private static final String INFO = SettingsUtil.getInfo("info-buffer_sizes.html", null);
        
        private BufferSizes(SettingsDialog d) {
            super(d);
            setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
            setLayout(new GridBagLayout());
            setTitle(Language.getString("settings.bufferSizes.title"));
            
            GridBagConstraints gbc;
            
            gbc = d.makeGbc(0, 0, 1, 1);
            add(new JLabel(INFO), gbc);
            
            gbc = d.makeGbc(0, 1, 1, 1);
            gbc.fill = GridBagConstraints.BOTH;
            gbc.weightx = 1;
            gbc.weighty = 1;
            SimpleTableEditor<Long> editor = d.addLongMapSetting("bufferSizes", 300, 200,
                    Language.getString("settings.bufferSizes.column.tab"),
                    Language.getString("settings.bufferSizes.column.size"));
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
    
}
