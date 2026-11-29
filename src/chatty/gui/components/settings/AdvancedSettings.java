
package chatty.gui.components.settings;

import chatty.WhisperManager;
import chatty.gui.components.LinkLabel;
import chatty.lang.Language;
import java.awt.GridBagConstraints;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Stuff.
 * 
 * @author tduva
 */
public class AdvancedSettings extends SettingsPanel {
    
    public AdvancedSettings(final SettingsDialog d) {

        JPanel connection = addTitledPanel(Language.getString("settings.section.connection"), 1);

        connection.add(new JLabel(Language.getString("settings.connection.server")),
                d.makeGbc(0, 0, 1, 1, GridBagConstraints.EAST));
        connection.add(d.addSimpleStringSetting("serverDefault", 20, true),
                d.makeGbc(1, 0, 1, 1, GridBagConstraints.WEST));
        
        connection.add(new JLabel(Language.getString("settings.connection.ports")),
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.EAST));
        connection.add(d.addSimpleStringSetting("portDefault", 14, true),
                d.makeGbc(1, 1, 1, 1, GridBagConstraints.WEST));
        
        connection.add(new JLabel(Language.getString("settings.connection.info")),
                d.makeGbc(0, 2, 2, 1));
        
        connection.add(d.addSimpleBooleanSetting("membershipEnabled"),
                d.makeGbc(0, 4, 2, 1, GridBagConstraints.NORTHWEST));
        
        JPanel login = addTitledPanel(Language.getString("settings.section.loginSettings"), 2);
        
        login.add(d.addSimpleBooleanSetting("allowTokenOverride"),
                d.makeGbc(0, 5, 2, 1, GridBagConstraints.WEST));
        
        JPanel whisper = addTitledPanel(Language.getString("settings.section.whisper"), 3);
        
        whisper.add(
                d.addSimpleBooleanSetting("whisperEnabled"),
                d.makeGbc(0, 0, 3, 1, GridBagConstraints.WEST)
        );
        
        whisper.add(
                d.addSimpleBooleanSetting("whisperWhitelist"),
                d.makeGbc(4, 1, 1, 1, GridBagConstraints.EAST)
        );
        
        whisper.add(new JLabel(Language.getString("settings.whisper.display")),
                d.makeGbc(3, 0, 1, 1));
        
        Map<Long, String> displayMode = new LinkedHashMap<>();
        displayMode.put(Long.valueOf(WhisperManager.DISPLAY_IN_CHAT), Language.getString("settings.whisper.display.chat"));
        displayMode.put(Long.valueOf(WhisperManager.DISPLAY_ONE_WINDOW), Language.getString("settings.whisper.display.oneWindow"));
        displayMode.put(Long.valueOf(WhisperManager.DISPLAY_PER_USER), Language.getString("settings.whisper.display.perUser"));
        ComboLongSetting displayModeSetting = new ComboLongSetting(displayMode);
        d.addLongSetting("whisperDisplayMode", displayModeSetting);
        whisper.add(displayModeSetting,
                d.makeGbc(4, 0, 1, 1));
        
        whisper.add(new LinkLabel(Language.getString("settings.whisper.help"), d.getLinkLabelListener()),
                d.makeGbc(2, 1, 2, 1));
        
        
        whisper.add(d.addSimpleBooleanSetting("whisperAutoRespond"),
                d.makeGbc(0, 2, 5, 1, GridBagConstraints.WEST));
        
        whisper.add(SettingsUtil.createPanel("whisperAutoRespondCustom",
                d.addEditorStringSetting("whisperAutoRespondCustom", 10, true, Language.getString("settings.label.whisperAutoRespondCustom").replaceAll("[:：]", ""), false, null)),
                d.makeGbc(0, 3, 5, 1));
    }
}
