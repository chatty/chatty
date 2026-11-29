
package chatty.gui.components.settings;

import chatty.Chatty;
import chatty.Chatty.PathType;
import chatty.gui.GuiUtil;
import chatty.gui.components.LinkLabel;
import chatty.gui.notifications.Notification;
import chatty.lang.Language;
import chatty.util.Debugging;
import chatty.util.Sound;
import chatty.util.StringUtil;
import chatty.util.commands.CustomCommand;
import chatty.util.settings.Settings;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

/**
 *
 * @author tduva
 */
public class NotificationSettings extends SettingsPanel {
    
    public final static long NOTIFICATION_TYPE_OFF = -1;
    public final static long NOTIFICATION_TYPE_CUSTOM = 0;
    public final static long NOTIFICATION_TYPE_TRAY = 1;
    public final static long NOTIFICATION_TYPE_COMMAND = 2;

    private final ComboLongSetting nType;
    private final ComboLongSetting nScreen;
    private final ComboLongSetting nPosition;
    private final DurationSetting nDisplayTime;
    private final DurationSetting nMaxDisplayTime;
    private final JCheckBox userActivity;
    private final EditorStringSetting nCommand;
    
    private final PathSetting soundsPath;
    private final ComboStringSetting soundFiles;
    
    private final JLabel filesResult = new JLabel();
    
    private final NotificationEditor editor;
    
    public NotificationSettings(SettingsDialog d, Settings settings) {
        // Expand
        super(true);
        
        GridBagConstraints gbc;
        
        //==========================
        // Events
        //==========================
        editor = new NotificationEditor(d, settings);
        editor.setLinkLabelListener(d.getSettingsHelpLinkLabelListener());
        
        //=======================
        // Notification Settings
        //=======================
        JPanel notificationSettings = new JPanel(new GridBagLayout());

        gbc = d.makeGbc(0, 0, 4, 1, GridBagConstraints.WEST);
        gbc.insets = new Insets(10,5,4,5);
        
        Map<Long, String> nTypeOptions = new LinkedHashMap<>();
        nTypeOptions.put(NOTIFICATION_TYPE_OFF, Language.getString("settings.general.off"));
        nTypeOptions.put(NOTIFICATION_TYPE_CUSTOM, Language.getString("settings.nType.option.custom"));
        nTypeOptions.put(NOTIFICATION_TYPE_TRAY, Language.getString("settings.nType.option.tray"));
        nTypeOptions.put(NOTIFICATION_TYPE_COMMAND, Language.getString("settings.nType.option.command"));
        nType = new ComboLongSetting(nTypeOptions);

        nType.addItemListener(new ItemListener() {

            @Override
            public void itemStateChanged(ItemEvent e) {
                updateSettingsState();
            }
        });
        d.addLongSetting("nType", nType);
        notificationSettings.add(nType, gbc);
        
        notificationSettings.add(SettingsUtil.createLabel("nPosition"),
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.EAST));
        
        Map<Long, String> nPositionOptions = new LinkedHashMap<>();
        nPositionOptions.put(Long.valueOf(0), Language.getString("settings.long.nPosition.option.0"));
        nPositionOptions.put(Long.valueOf(1), Language.getString("settings.long.nPosition.option.1"));
        nPositionOptions.put(Long.valueOf(2), Language.getString("settings.long.nPosition.option.2"));
        nPositionOptions.put(Long.valueOf(3), Language.getString("settings.long.nPosition.option.3"));
        nPosition = new ComboLongSetting(nPositionOptions);
        d.addLongSetting("nPosition", nPosition);
        gbc = d.makeGbc(1, 1, 1, 1, GridBagConstraints.WEST);
        notificationSettings.add(nPosition, gbc);
        
        notificationSettings.add(SettingsUtil.createLabel("nScreen"),
                d.makeGbc(0, 2, 1, 1, GridBagConstraints.EAST));
        
        Map<Long, String> nScreenOptions = new LinkedHashMap<>();
        nScreenOptions.put(Long.valueOf(-1), Language.getString("settings.general.auto"));
        nScreenOptions.put(Long.valueOf(0), "1");
        nScreenOptions.put(Long.valueOf(1), "2");
        nScreenOptions.put(Long.valueOf(2), "3");
        nScreenOptions.put(Long.valueOf(3), "4");
        nScreen = new ComboLongSetting(nScreenOptions);
        d.addLongSetting("nScreen", nScreen);
        notificationSettings.add(nScreen,
                d.makeGbc(1, 2, 1, 1, GridBagConstraints.WEST));

        
        notificationSettings.add(SettingsUtil.createLabel("nDisplayTime"),
                d.makeGbc(2, 1, 1, 1, GridBagConstraints.EAST));
        
        nDisplayTime = new DurationSetting(3, true);
        d.addLongSetting("nDisplayTime", nDisplayTime);
        notificationSettings.add(nDisplayTime,
                d.makeGbc(3, 1, 1, 1, GridBagConstraints.WEST));
        
        
        userActivity = d.addSimpleBooleanSetting("nActivity");
        notificationSettings.add(userActivity,
                d.makeGbc(2, 2, 1, 1, GridBagConstraints.EAST));
        //main.add(new JLabel("Max Display Time:"), d.makeGbc(2, 2, 1, 1, GridBagConstraints.EAST));
        
        nMaxDisplayTime = new DurationSetting(3, true);
        d.addLongSetting("nMaxDisplayTime", nMaxDisplayTime);
        notificationSettings.add(nMaxDisplayTime,
                d.makeGbc(3, 2, 1, 1, GridBagConstraints.WEST));
        
        notificationSettings.add(d.addSimpleBooleanSetting("nKeepOpenOnHover"),
                SettingsDialog.makeGbc(2, 3, 2, 1, GridBagConstraints.WEST));

        notificationSettings.add(SettingsUtil.createLabel("nCommand"), d.makeGbc(0, 4, 1, 1, GridBagConstraints.EAST));

        nCommand = d.addEditorStringSetting("nCommand", 20, true, Language.getString("settings.osCommand.editTitle"), false, ""
                + "<html><body style='width: 400px;'>"
                + Language.getString("settings.nCommand.info"), new Editor.Tester() {

            @Override
            public String test(Window parent, Component component, int x, int y, String value) {
                String result = GuiUtil.showCommandNotification(value, Language.getString("settings.nCommand.testTitle"),
                        Language.getString("settings.nCommand.testMessage"),
                        "#example_channel");
                JOptionPane.showMessageDialog(component, result);
                return null;
            }
        });
        notificationSettings.add(nCommand, d.makeGbc(1, 4, 3, 1, GridBagConstraints.WEST));

        //================
        // Sound Settings
        //================
        JPanel soundSettings = new JPanel(new GridBagLayout());
        
        gbc = d.makeGbc(0, 0, 3, 1, GridBagConstraints.WEST);
        JCheckBox soundsEnabled = d.addSimpleBooleanSetting("sounds");
        soundSettings.add(soundsEnabled, gbc);
        
        gbc = d.makeGbc(0, 1, 3, 1, GridBagConstraints.WEST);
        gbc.insets = new Insets(8,10,2,6);
        soundSettings.add(new JLabel(Language.getString("settings.sounds.folderInfo")), gbc);
        
        gbc = d.makeGbc(0, 2, 3, 1);
        gbc.insets = new Insets(3,10,3,8);
        
        PathSetting path = new PathSetting(d, Chatty.getDefaultPath(Chatty.PathType.SOUND).toString());
        d.addStringSetting("soundsPath", path);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        soundSettings.add(path, gbc);
        soundsPath = path;
        path.setPathChangeListener(p -> {
            scanFiles(false);
        });
        
        gbc = d.makeGbc(1, 3, 1, 1, GridBagConstraints.EAST);
        JButton rescanButton = new JButton(Language.getString("settings.sounds.rescan"));
        GuiUtil.smallButtonInsets(rescanButton);
        rescanButton.addActionListener(e -> {
            scanFiles(true);
        });
        rescanButton.setActionCommand("scanFolder");
        soundSettings.add(rescanButton, gbc);
        
        gbc = d.makeGbc(0, 3, 1, 1, GridBagConstraints.EAST);
        gbc.weightx = 1;
        soundSettings.add(filesResult, gbc);
        
        //---------------
        // Output Device
        //---------------
        JPanel devicePanel = new JPanel();
        devicePanel.add(new JLabel(Language.getString("settings.sounds.outputDevice")));
        DialogComboSetting device = new DialogComboSetting(d,
                () -> {
                    Map<String, String> devicePresets = new HashMap<>();
                    devicePresets.put("", Language.getString("settings.sounds.defaultDevice"));
                    for (String dev : Sound.getDeviceNames()) {
                        devicePresets.put(dev, dev);
                    }
                    return devicePresets;
                },
                value -> {
                    if (value.isEmpty()) {
                        return Language.getString("settings.sounds.defaultDevice");
                    }
                    return value;
                });
        device.addSettingChangeListener(s -> Sound.setDeviceName(s.getSettingValue()));
        d.addStringSetting("soundDevice", device);
        devicePanel.add(device);
        gbc = d.makeGbc(0, 4, 2, 1);
        soundSettings.add(devicePanel, gbc);
        
        //--------------------------
        // Sound Test
        //--------------------------
        JPanel soundTestPanel = new JPanel(new GridBagLayout());
        soundTestPanel.setBorder(BorderFactory.createTitledBorder(Language.getString("settings.sounds.testTitle")));
        
        SliderLongSetting volumeSlider = new SliderLongSetting(JSlider.HORIZONTAL, 0, 100, 0);
        volumeSlider.setMajorTickSpacing(10);
        volumeSlider.setMinorTickSpacing(5);
        volumeSlider.setPaintTicks(true);
        volumeSlider.setSettingValue(50L);
        
        soundFiles = new ComboStringSetting(new String[]{});
        
        JButton playSound = new JButton(Language.getString("settings.sounds.play"));
        playSound.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    String file = soundFiles.getSettingValue();
                    if (file != null && !file.isEmpty()) {
                        long volume = volumeSlider.getSettingValue();
                        Sound.play(soundsPath.getCurrentPath().resolve(file), volume, "test", -1);
                    }
                }
                catch (Exception ex) {
                    GuiUtil.showNonModalMessage(d, Language.getString("settings.sounds.playError"),
                            ex.toString(),
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        
        soundTestPanel.add(new JLabel(Language.getString("settings.sounds.file")),
                d.makeGbc(0, 0, 1, 1, GridBagConstraints.EAST));
        soundTestPanel.add(soundFiles,
                d.makeGbc(1, 0, 1, 1, GridBagConstraints.WEST));
        soundTestPanel.add(new JLabel(Language.getString("settings.notifications.soundVolume")),
                d.makeGbc(0, 1, 1, 1, GridBagConstraints.EAST));
        soundTestPanel.add(playSound,
                d.makeGbc(2, 0, 1, 1, GridBagConstraints.WEST));
        soundTestPanel.add(volumeSlider,
                d.makeGbc(1, 1, 2, 1, GridBagConstraints.WEST));
        
        gbc = d.makeGbc(0, 10, 3, 1);
        gbc.insets = new Insets(20, 20, 5, 20);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        soundSettings.add(soundTestPanel, gbc);
        
        //--------------------------
        // Sound Command
        //--------------------------
        JPanel soundCommandPanel = new JPanel(new GridBagLayout());
        soundCommandPanel.setBorder(BorderFactory.createTitledBorder(Language.getString("settings.soundCommand.title")));
        
        JCheckBox soundCommandEnabled = d.addSimpleBooleanSetting("soundCommandEnabled");
        soundCommandPanel.add(soundCommandEnabled, SettingsDialog.makeGbc(0, 0, 1, 1));
        
        EditorStringSetting soundCommand = d.addEditorStringSetting("soundCommand", 20, true, Language.getString("settings.osCommand.editTitle"), false, ""
                + "<html><body style='width: 400px;'>"
                + Language.getString("settings.soundCommand.info"), new Editor.Tester() {

            @Override
            public String test(Window parent, Component component, int x, int y, String value) {
                String result = Language.getString("settings.soundCommand.noFile");
                
                String file = soundFiles.getSettingValue();
                if (file != null && !file.isEmpty()) {
                    CustomCommand command = CustomCommand.parse(value);
                    long volume = volumeSlider.getSettingValue();
                    result = Sound.get().runCommand(command, soundsPath.getCurrentPath().resolve(file), volume);
                }
                JOptionPane.showMessageDialog(component, result);
                return null;
            }
        });
        soundCommandPanel.add(soundCommand, SettingsDialog.makeGbcSub(0, 1, 1, 1, GridBagConstraints.WEST));
        
        Runnable updateSoundCommand = () -> {
            Sound.setCommand(soundCommandEnabled.isSelected(), soundCommand.getSettingValue());
        };
        soundCommandEnabled.addItemListener(e -> updateSoundCommand.run());
        soundCommand.setChangeListener(e -> updateSoundCommand.run());
        
        SettingsUtil.addSubsettings(soundCommandEnabled, soundCommand);
        
        gbc = d.makeGbc(0, 11, 3, 1);
        gbc.insets = new Insets(20, 20, 5, 20);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        soundSettings.add(soundCommandPanel, gbc);
        
        //--------------------------
        // Info
        //--------------------------
        soundSettings.add(new JLabel("<html><body width='300px'>"+Language.getString("settings.sounds.wavInfo")),
                d.makeGbc(0, 6, 2, 1));
        
        //======
        // Tabs
        //======
        JPanel notificationsPanel = addTitledPanel(Language.getString("settings.page.notifications"), 0, true);
        
        JTabbedPane tabs = new JTabbedPane();
        gbc = GuiUtil.makeGbc(0, 0, 2, 1);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1;
        gbc.weighty = 1;
        notificationsPanel.add(tabs, gbc);

        editor.setPreferredSize(new Dimension(10,260));
        tabs.add(l("tab.events"), editor);
        tabs.setToolTipTextAt(0, l("tab.events.tip"));
        // Needs to start at "Off", since no event will be triggered at first
        tabs.add(l("tab.notificationSettingsOff"), GuiUtil.northWrap(notificationSettings));
        tabs.add(l("tab.soundSettingsOff"), GuiUtil.northWrap(soundSettings));

        nType.addActionListener(e -> {
            if (nType.getSettingValue() != NOTIFICATION_TYPE_OFF) {
                tabs.setTitleAt(1, l("tab.notificationSettings"));
            } else {
                tabs.setTitleAt(1, l("tab.notificationSettingsOff"));
            }
        });
        
        soundsEnabled.addItemListener(e -> {
            if (soundsEnabled.isSelected()) {
                tabs.setTitleAt(2, l("tab.soundSettings"));
            } else {
                tabs.setTitleAt(2, l("tab.soundSettingsOff"));
            }
        });
        
        notificationsPanel.add(d.addSimpleBooleanSetting("nHideOnStart"),
                d.makeGbc(0, 1, 2, 1, GridBagConstraints.WEST));
        
        notificationsPanel.add(d.addSimpleBooleanSetting("nInfoMsgEnabled"),
                d.makeGbc(0, 2, 1, 1, GridBagConstraints.WEST));
        
        gbc = d.makeGbcStretchHorizontal(1, 2, 1, 1);
        gbc.insets = new Insets(5, 3, 5, 30);
        notificationsPanel.add(d.addSimpleStringSetting("nInfoMsgTarget", 5, true),
                gbc);
        
        String tip = StringUtil.randomString(new String[]{
            Language.getString("settings.notifications.tip1"),
            Language.getString("settings.notifications.tip2"),
            Language.getString("settings.notifications.tip3")
        });
        GuiUtil.makeGbc(0, 1, 2, 1, GridBagConstraints.WEST);
        notificationsPanel.add(new JLabel(tip),
                d.makeGbc(0, 3, 2, 1, GridBagConstraints.WEST));
        
        //=======
        // Other
        //=======
        add(new LinkLabel(Language.getString("settings.notifications.followedMoved"),
                d.getLinkLabelListener()), getGbc(10));
        
        updateSettingsState();
    }
    
    protected static String l(String id) {
        return Language.getString("settings.notifications."+id);
    }
    
    private void updateSettingsState() {
        boolean enabled = nType.getSettingValue().equals(Long.valueOf(0));
        boolean cmdEnabled = nType.getSettingValue().equals(Long.valueOf(2));

        nPosition.setEnabled(enabled);
        nScreen.setEnabled(enabled);
        nDisplayTime.setEnabled(enabled);
        nMaxDisplayTime.setEnabled(enabled);
        userActivity.setEnabled(enabled);
        nCommand.setEnabled(cmdEnabled);
    }
    
    protected void setData(List<Notification> data) {
        editor.setData(data);
    }
    
    protected List<Notification> getData() {
        return editor.getData();
    }
    
    
    
    protected void scanFiles(boolean showMessage) {
        Path path = soundsPath.getCurrentPath();
        if (path == null) {
            if (showMessage) {
                JOptionPane.showMessageDialog(this, Language.getString("settings.sounds.invalidFolder"));
            }
            editor.setSoundFiles(Chatty.getPath(PathType.SETTINGS), new String[0]);
            filesResult.setText(Language.getString("settings.sounds.error"));
            return;
        }
        Debugging.println("scan Files "+path);
        File file = path.toFile();
        File[] files = file.listFiles(new WavFilenameFilter());
        String resultText = "";
        String warningText = "";
        if (files == null) {
            resultText = Language.getString("settings.sounds.scanError");
            editor.setSoundFiles(path, new String[0]);
        } else {
            if (files.length == 0) {
                resultText = Language.getString("settings.sounds.noFiles");
            } else {
                resultText = Language.getString("settings.sounds.filesFound", files.length);
            }
            String[] fileNames = new String[files.length];
            for (int i=0;i<files.length;i++) {
                fileNames[i] = files[i].getName();
            }
            Arrays.sort(fileNames);
            editor.setSoundFiles(path, fileNames);
            soundFiles.clear();
            for (String fileName : fileNames) {
                soundFiles.add(fileName);
            }
        }
        if (showMessage) {
            JOptionPane.showMessageDialog(this, resultText+warningText);
        }
        filesResult.setText(resultText);
    }

    public void selectItem(long id) {
        editor.setSelected(id);
    }
    
    private class MyButtonListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            if (e.getActionCommand().equals("openFolder")) {
//                MiscUtil.openFolder(new File(FILE_PATH), d);
            } else if (e.getActionCommand().equals("scanFolder")) {
                scanFiles(true);
            }
        }
        
    }
    
    private static class WavFilenameFilter implements FilenameFilter {

        @Override
        public boolean accept(File dir, String name) {
            if (name.endsWith(".wav")) {
                return true;
            }
            return false;
        }
        
    }
    
    
}
