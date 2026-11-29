
package chatty.gui.components.settings;

import chatty.SettingsManager;
import chatty.lang.Language;
import java.awt.GridBagConstraints;
import static java.awt.GridBagConstraints.EAST;
import static java.awt.GridBagConstraints.WEST;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 *
 * @author tduva
 */
public class NameSettings extends SettingsPanel {
    
    private final SimpleTableEditor customNamesEditor;
    
    public NameSettings(SettingsDialog d) {
        
        GridBagConstraints gbc;
        
        JPanel main = addTitledPanel(Language.getString("settings.section.names"), 0);
        
        Map<Long, String> displayNamesModeSettings = new LinkedHashMap<>();
        displayNamesModeSettings.put(SettingsManager.DISPLAY_NAMES_MODE_USERNAME, Language.getString("settings.displayNamesMode.option.username"));
        displayNamesModeSettings.put(SettingsManager.DISPLAY_NAMES_MODE_CAPITALIZED, Language.getString("settings.displayNamesMode.option.capitalized"));
        displayNamesModeSettings.put(SettingsManager.DISPLAY_NAMES_MODE_LOCALIZED, Language.getString("settings.displayNamesMode.option.localized"));
        displayNamesModeSettings.put(SettingsManager.DISPLAY_NAMES_MODE_BOTH, Language.getString("settings.displayNamesMode.option.both"));
        
        ComboLongSetting displayNamesMode = new ComboLongSetting(displayNamesModeSettings);
        d.addLongSetting("displayNamesMode", displayNamesMode);

        SettingsUtil.addLabeledComponent(main, "displayNamesMode", 0, 0, 2, EAST, displayNamesMode);
        
        ComboLongSetting displayNamesModeUserlist = new ComboLongSetting(displayNamesModeSettings);
        d.addLongSetting("displayNamesModeUserlist", displayNamesModeUserlist);
        
        SettingsUtil.addLabeledComponent(main, "displayNamesModeUserlist", 0, 1, 2, EAST, displayNamesModeUserlist);
        
        main.add(new JLabel("<html><body style=\"width:300px\">"
                + Language.getString("settings.displayNamesMode.note")),
                d.makeGbc(0, 2, 3, 1));
        
        
        main.add(d.addSimpleBooleanSetting("capitalizedNames"),
                d.makeGbc(0, 3, 3, 1, GridBagConstraints.WEST));

        JPanel other = addTitledPanel(Language.getString("settings.section.other"), 1);
        
        //----------
        // Mentions
        //----------
        SimpleBooleanSetting mentions = d.makeSimpleBooleanSetting("mentions");
        // Smaller border to align with setting below (not completely empty to
        // accomodate focus rectangle)
        mentions.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        SimpleBooleanSetting mentionsBold = d.makeSimpleBooleanSetting("mentionsBold");
        SimpleBooleanSetting mentionsUnderline = d.makeSimpleBooleanSetting("mentionsUnderline");
        SimpleBooleanSetting mentionsColored = d.makeSimpleBooleanSetting("mentionsColored");
        
        other.add(mentions,
                d.makeGbc(0, 0, 1, 1, GridBagConstraints.EAST));
        other.add(mentionsBold,
                d.makeGbc(1, 0, 1, 1, GridBagConstraints.WEST));
        other.add(mentionsUnderline,
                d.makeGbc(2, 0, 1, 1, GridBagConstraints.WEST));
        other.add(mentionsColored,
                d.makeGbc(3, 0, 1, 1, GridBagConstraints.WEST));
        
        d.addLongSetting("mentions", new CompoundBooleanSetting(mentions, mentionsBold, mentionsUnderline, mentionsColored));
        SettingsUtil.addSubsettings(mentions, mentionsBold, mentionsUnderline, mentionsColored);
        
        //---------------
        // Mentions Info
        //---------------
        SimpleBooleanSetting mentionsInfo = d.makeSimpleBooleanSetting("mentionsInfo");
        // Smaller border to align with setting below (not completely empty to
        // accomodate focus rectangle)
        mentionsInfo.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        SimpleBooleanSetting mentionsBoldInfo = d.makeSimpleBooleanSetting("mentionsBold");
        SimpleBooleanSetting mentionsUnderlineInfo = d.makeSimpleBooleanSetting("mentionsUnderline");
        SimpleBooleanSetting mentionsColoredInfo = d.makeSimpleBooleanSetting("mentionsColored");
        
        other.add(mentionsInfo,
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.EAST));
        other.add(mentionsBoldInfo,
                d.makeGbc(1, 1, 1, 1, GridBagConstraints.WEST));
        other.add(mentionsUnderlineInfo,
                d.makeGbc(2, 1, 1, 1, GridBagConstraints.WEST));
        other.add(mentionsColoredInfo,
                d.makeGbc(3, 1, 1, 1, GridBagConstraints.WEST));
        
        d.addLongSetting("mentionsInfo", new CompoundBooleanSetting(mentionsInfo, mentionsBoldInfo, mentionsUnderlineInfo, mentionsColoredInfo));
        SettingsUtil.addSubsettings(mentionsInfo, mentionsBoldInfo, mentionsUnderlineInfo, mentionsColoredInfo);
        
        //-------------------
        // Mark Hovered User
        //-------------------
        gbc = d.makeGbc(0, 2, 1, 1, GridBagConstraints.EAST);
        // +1 on the right to align properly
        gbc.insets = new Insets(5, 5, 5, 6);
        JLabel markHoveredUserLabel = SettingsUtil.createLabel("markHoveredUser");
        JComboBox markHoveredUser = d.addComboLongSetting("markHoveredUser", new int[]{0,1,2,3,4});
        markHoveredUserLabel.setLabelFor(markHoveredUser);
        other.add(markHoveredUserLabel,
                gbc);
        other.add(markHoveredUser,
                d.makeGbc(1, 2, 3, 1, GridBagConstraints.WEST));
        
        //--------------------------
        // Mention Messages
        //--------------------------
        gbc = d.makeGbc(0, 3, 1, 1, GridBagConstraints.EAST);
        gbc.insets = new Insets(5, 5, 5, 6);
        JLabel mentionMessagesLabel = SettingsUtil.createLabel("mentionMessages");
        JComboBox mentionMessages = d.addComboLongSetting("mentionMessages", new int[]{0,1,2,3,4,5,6,7,8,9,10});
        mentionMessagesLabel.setLabelFor(mentionMessages);
        other.add(mentionMessagesLabel, gbc);
        other.add(mentionMessages, d.makeGbc(1, 3, 3, 1, GridBagConstraints.WEST));
        
        //--------------------------
        // Custom Names
        //--------------------------
        JPanel custom = addTitledPanel(Language.getString("settings.section.customNames"), 2, true);
        customNamesEditor = d.addStringMapSetting("customNames", 270, 200,
                Language.getString("settings.customNames.column.username"),
                Language.getString("settings.customNames.column.name"));
        customNamesEditor.setKeyFilter("[^\\w]");
        
        gbc = d.makeGbc(0, 0, 1, 1);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1;
        gbc.weighty = 1;
        custom.add(customNamesEditor, gbc);
        
        gbc = d.makeGbc(1, 0, 1, 1);
        gbc.anchor = GridBagConstraints.NORTH;
        custom.add(new JLabel("<html><body style='width:100px'>"
                + Language.getString("settings.customNames.info")), gbc);
    }
    
    public void editCustomName(String item) {
        customNamesEditor.edit(item);
    }
    
}
