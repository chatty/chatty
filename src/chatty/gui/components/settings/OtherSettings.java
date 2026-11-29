
package chatty.gui.components.settings;

import chatty.Chatty;
import chatty.Chatty.PathType;
import chatty.gui.components.LinkLabel;
import chatty.lang.Language;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import static java.awt.GridBagConstraints.WEST;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * More settings..
 * 
 * @author tduva
 */
public class OtherSettings extends SettingsPanel {
    
    private static final String INFO = "<html><body style='width:300px'>"
            + Language.getString("settings.graphics.info");
    
    private static final String INFO_WRITER = "<html><body style='width:300px'>"
            + Language.getString("settings.statusWriter.info")
            + "<p>"+Language.getString("settings.statusWriter.example")+"</p>"
            + "<p><code> joshimuz status.txt %title %game (%viewers)<br />"
            + " joshimuz status.txt offline Stream offline</code></p>";
    
    public OtherSettings(SettingsDialog d) {
        
        JPanel graphics = addTitledPanel(Language.getString("settings.section.graphics"), 0);
        JPanel updates = addTitledPanel(Language.getString("settings.section.updates"), 1);
        JPanel other = addTitledPanel(Language.getString("settings.section.other"), 2);
        JPanel paths = addTitledPanel(Language.getString("settings.section.paths"), 3);

        //------------------
        // Graphics settings
        //------------------
        graphics.add(new JLabel(INFO), d.makeGbc(0, 0, 2, 1));

        graphics.add(d.addSimpleBooleanSetting("nod3d"),
                d.makeGbc(0, 1, 1, 1));

        graphics.add(d.addSimpleBooleanSetting("noddraw"),
                d.makeGbc(1, 1, 1, 1));
        
        SettingsUtil.addLabeledComponent(graphics, "uiScale", 0, 2, 1, GridBagConstraints.EAST,
                d.addComboLongSetting("uiScale", 0, 100, 125, 150, 175, 200));
        
        //--------
        // Updates
        //--------
        JLabel info = new JLabel(SettingConstants.HTML_PREFIX+Language.getString("settings.updates.info"));
        updates.add(info,
                d.makeGbc(0, 0, 1, 1));
        
        JCheckBox versionCheck = d.addSimpleBooleanSetting("checkNewVersion");
        updates.add(versionCheck,
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.WEST));
        
        JCheckBox versionCheckBeta = d.addSimpleBooleanSetting("checkNewBeta");
        updates.add(versionCheckBeta,
                d.makeGbcSub(0, 2, 1, 1, GridBagConstraints.WEST));
        
        versionCheckBeta.setEnabled(false);
        versionCheck.addItemListener(e -> {
            versionCheckBeta.setEnabled(versionCheck.isEnabled() && versionCheck.isSelected());
        });
        if (!Chatty.VERSION_CHECK_ENABLED) {
            versionCheck.setEnabled(false);
            versionCheck.setToolTipText(Language.getString("settings.updates.disabled"));
        }
        
        //---------------
        // Other settings
        //---------------
        other.add(d.addSimpleBooleanSetting("newsAutoRequest"),
                d.makeGbc(0, 5, 3, 1, GridBagConstraints.WEST));
        
        other.add(d.addSimpleBooleanSetting("enableStatusWriter"),
                d.makeGbc(0, 6, 2, 1));
        
        other.add(d.addEditorStringSetting(
                "statusWriter", 20, true, Language.getString("settings.boolean.enableStatusWriter"), true, INFO_WRITER),
                d.makeGbc(2, 6, 1, 1));
        
        SettingsUtil.addLabeledComponent(other, "titleAddition", 0, 8, 2, WEST,
                d.addSimpleStringSetting("titleAddition", 10, true));
        
        other.add(d.addSimpleBooleanSetting("abSaveOnChange"),
                d.makeGbc(0, 9, 3, 1, GridBagConstraints.WEST));
        
        JPanel pronouns = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        JCheckBox pronouns1 = d.addSimpleBooleanSetting("pronouns");
        pronouns.add(pronouns1);
        pronouns.add(new LinkLabel(Language.getString("settings.pronouns.source"), d.getLinkLabelListener()));
        other.add(pronouns,
                SettingsDialog.makeGbc(0, 10, 3, 1, GridBagConstraints.WEST));
        
        JCheckBox pronouns2 = d.addSimpleBooleanSetting("pronounsChat");
        other.add(pronouns2,
                SettingsDialog.makeGbcSub(0, 11, 3, 1, GridBagConstraints.WEST));
        
        SettingsUtil.addSubsettings(pronouns1, pronouns2);
        
        //--------------------------
        // Paths
        //--------------------------
        PathSetting cachePath = new PathSetting(d, Chatty.getDefaultPath(PathType.CACHE).toString());
        d.addStringSetting("cachePath", cachePath);
        SettingsUtil.addLabeledComponent(paths, "cachePath", 0, 0, 1, GridBagConstraints.NORTHEAST, cachePath, true);
        
        PathSetting imgPath = new PathSetting(d, Chatty.getDefaultPath(PathType.IMAGE).toString());
        d.addStringSetting("imgPath", imgPath);
        SettingsUtil.addLabeledComponent(paths, "imgPath", 0, 1, 1, GridBagConstraints.NORTHEAST, imgPath, true);
        
        PathSetting exportPath = new PathSetting(d, Chatty.getDefaultPath(PathType.EXPORT).toString());
        d.addStringSetting("exportPath", exportPath);
        SettingsUtil.addLabeledComponent(paths, "exportPath", 0, 2, 1, GridBagConstraints.NORTHEAST, exportPath, true);
    }
    
}
