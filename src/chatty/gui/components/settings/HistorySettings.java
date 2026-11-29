
package chatty.gui.components.settings;

import chatty.gui.components.LinkLabel;
import chatty.lang.Language;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;


/**
 *
 * @author tduva
 */
public class HistorySettings extends SettingsPanel implements ActionListener {

    private final JButton clearHistory = new JButton(Language.getString("settings.history.clear"));
    private final SettingsDialog d;
    //private final JButton removeOld = new JButton("Remove old entries");

    public HistorySettings(SettingsDialog d) {
        this.d = d;

        // History group
        JPanel main = addTitledPanel(Language.getString("settings.section.channelHistory"), 0);

        GridBagConstraints gbc;

        gbc = d.makeGbc(0, 0, 1, 1);
        gbc.anchor = GridBagConstraints.WEST;
        main.add(d.addSimpleBooleanSetting("saveChannelHistory"), gbc);

        JPanel days = new JPanel();
        ((FlowLayout)days.getLayout()).setVgap(0);
        days.add(d.addSimpleBooleanSetting("historyClear"));
        days.add(d.addSimpleLongSetting("channelHistoryKeepDays", 3, true));
        days.add(new JLabel(Language.getString("settings.history.days")));

        gbc = d.makeGbc(0, 2, 1, 1);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0,20,5,5);
        main.add(days, gbc);

        gbc = d.makeGbc(0, 3, 1, 1);
        gbc.insets = new Insets(5, 20, 10, 5);
        main.add(new JLabel("<html><body style='width: 280px'>"
                + Language.getString("settings.history.expiredInfo")), gbc);

        gbc = d.makeGbc(0, 4, 1, 1);
        gbc.anchor = GridBagConstraints.WEST;
        main.add(clearHistory, gbc);

        clearHistory.addActionListener(this);

        JPanel presets = addTitledPanel(Language.getString("settings.section.statusHistory"), 1);

        gbc = d.makeGbc(0, 0, 1, 1);
        gbc.anchor = GridBagConstraints.WEST;
        presets.add(d.addSimpleBooleanSetting("saveStatusHistory"), gbc);

        JPanel daysPresets = new JPanel();
        ((FlowLayout)daysPresets.getLayout()).setVgap(0);
        daysPresets.add(d.addSimpleBooleanSetting("statusHistoryClear"));
        daysPresets.add(d.addSimpleLongSetting("statusHistoryKeepDays", 3, true));
        daysPresets.add(new JLabel(Language.getString("settings.history.days")));

        gbc = d.makeGbc(0, 2, 1, 1);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0,20,5,5);
        presets.add(daysPresets, gbc);
        
        
        JPanel externalHistory = addTitledPanel(Language.getString("settings.section.historyService"), 2);

        externalHistory.add(new LinkLabel(SettingConstants.HTML_PREFIX
                + Language.getString("settings.historyService.info"),
                d.getLinkLabelListener()),
                            SettingsDialog.makeGbc(0, 0, 2, 1, GridBagConstraints.NORTH));

        JCheckBox historyServiceEnabled = d.addSimpleBooleanSetting("historyServiceEnabled");
        externalHistory.add(historyServiceEnabled,
                            SettingsDialog.makeGbc(0, 1, 2, 1, GridBagConstraints.WEST));
        
        ComboLongSetting historyServiceLimit = d.addComboLongSetting("historyServiceLimit",
                                                               5, 10, 15, 20,
                                                               30, 40, 50, 60,
                                                               70, 80, 90, 100);
        SettingsUtil.addStandardSetting(externalHistory, "historyServiceLimit", 2, historyServiceLimit, true);

        String matchOptionsTip = Language.getString("settings.historyService.matchOptions.tip");
        JLabel matchOptionsLabel = new JLabel(Language.getString("settings.historyService.matchOptions"));
        matchOptionsLabel.setToolTipText(SettingsUtil.addTooltipLinebreaks(matchOptionsTip));
        externalHistory.add(matchOptionsLabel,
                            SettingsDialog.makeGbcSub2(0, 3, 2, 1, GridBagConstraints.WEST));
        
        JPanel matchOptions = new JPanel();
        matchOptions.add(d.addSimpleBooleanSetting("historyMessageHighlight", Language.getString("settings.page.highlight"), matchOptionsTip));
        matchOptions.add(d.addSimpleBooleanSetting("historyMessageIgnore", Language.getString("settings.page.ignore"), matchOptionsTip));
        matchOptions.add(d.addSimpleBooleanSetting("historyMessageMsgColors", Language.getString("settings.page.msgColors"), matchOptionsTip));
        matchOptions.add(d.addSimpleBooleanSetting("historyMessageRouting", Language.getString("settings.historyService.routing"), matchOptionsTip));
        matchOptions.add(d.addSimpleBooleanSetting("historyMessageNotifications", Language.getString("settings.page.notifications"), matchOptionsTip));
        
        externalHistory.add(matchOptions,
                            SettingsDialog.makeGbcSub2(0, 4, 2, 1, GridBagConstraints.WEST));
        
        externalHistory.add(new JLabel(Language.getString("settings.historyService.excluded")),
                            SettingsDialog.makeGbcSub2(0, 5, 2, 1, GridBagConstraints.WEST));
        
        ListSelector excludedChannels = d.addListSetting("historyServiceExcluded",
                                                        Language.getString("settings.listType.historyExcluded"),
                                                        250, 200,
                                                        false, true);
        final ChannelFormatter formatter = new ChannelFormatter();
        excludedChannels.setDataFormatter(formatter);
        externalHistory.add(excludedChannels, SettingsDialog.makeGbcSub2(0, 6, 2, 1, GridBagConstraints.WEST));
        
        SettingsUtil.addSubsettings(historyServiceEnabled, historyServiceLimit, excludedChannels);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == clearHistory) {
            int result = JOptionPane.showConfirmDialog(this,
                    Language.getString("settings.history.clearConfirm"),
                    Language.getString("settings.history.clear"),
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            
            if (result == JOptionPane.YES_OPTION) {
                d.clearHistory();
            }
        }
    }
}
