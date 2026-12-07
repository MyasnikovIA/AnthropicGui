package ru.miacomsoft.api.ui;

import ru.miacomsoft.api.AppConfig;
import ru.miacomsoft.api.util.VoiceRecorder;

import javax.sound.sampled.Mixer;
import javax.swing.*;
import java.awt.*;
import java.util.List;

public class SettingsDialog extends JDialog {

    private JTextField apiOriginField;
    private JPasswordField apiKeyField;
    private JTextField voskField;
    private JTextField ttsField;
    private JTextArea promptArea;
    private JSpinner tempSpinner;
    private JComboBox<String> voiceCombo;
    private JComboBox<String> audioDeviceCombo;

    public SettingsDialog(Frame owner) {
        super(owner, "Settings", true);
        setSize(700, 600);
        setLocationRelativeTo(owner);

        AppConfig cfg = AppConfig.getInstance();

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("General", createGeneralPanel(cfg));
        tabbedPane.addTab("Data", createDataPanel(cfg));

        add(tabbedPane, BorderLayout.CENTER);

        // Кнопки внизу
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn = new JButton("Save");
        JButton cancelBtn = new JButton("Cancel");

        saveBtn.addActionListener(e -> {
            cfg.setApiOrigin(apiOriginField.getText().trim());
            cfg.setApiKey(new String(apiKeyField.getPassword()).trim());
            cfg.setVoskOrigin(voskField.getText().trim());
            cfg.setTtsOrigin(ttsField.getText().trim());
            cfg.setSystemPrompt(promptArea.getText().trim());
            cfg.setTemperature(((Number) tempSpinner.getValue()).doubleValue());

            String voice = (String) voiceCombo.getSelectedItem();
            cfg.setTtsVoice(voice != null && voice.startsWith("tide") ? "tide" : "stella");

            String audioDevice = (String) audioDeviceCombo.getSelectedItem();
            if (audioDevice == null || audioDevice.startsWith("По умолчанию")) {
                cfg.setAudioDeviceName("");
            } else {
                cfg.setAudioDeviceName(audioDevice);
            }

            cfg.save();
            dispose();
        });

        cancelBtn.addActionListener(e -> dispose());
        btnPanel.add(cancelBtn);
        btnPanel.add(saveBtn);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private JPanel createGeneralPanel(AppConfig cfg) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        int row = 0;

        // System Prompt
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0; gbc.anchor = GridBagConstraints.NORTHWEST;
        panel.add(new JLabel("System Prompt:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.fill = GridBagConstraints.BOTH; gbc.weighty = 1;
        promptArea = new JTextArea(cfg.getSystemPrompt());
        promptArea.setLineWrap(true);
        promptArea.setWrapStyleWord(true);
        panel.add(new JScrollPane(promptArea), gbc);

        // Temperature
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0; gbc.weighty = 0; gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(new JLabel("Temperature:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        tempSpinner = new JSpinner(new SpinnerNumberModel(cfg.getTemperature(), 0.0, 2.0, 0.1));
        panel.add(tempSpinner, gbc);

        // TTS Voice
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("TTS Voice:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        voiceCombo = new JComboBox<>(new String[]{"stella (female)", "tide (male)"});
        voiceCombo.setSelectedItem(cfg.getTtsVoice().equals("tide") ? "tide (male)" : "stella (female)");
        panel.add(voiceCombo, gbc);

        // Audio Device (Voice Input)
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Микрофон / Источник звука:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;

        audioDeviceCombo = new JComboBox<>();
        audioDeviceCombo.addItem("По умолчанию (системный)");

        List<Mixer.Info> devices = VoiceRecorder.getAvailableInputDevices();
        for (Mixer.Info m : devices) {
            audioDeviceCombo.addItem(m.getName());
        }

        // Восстанавливаем выбор из настроек
        String savedDevice = cfg.getAudioDeviceName();
        if (savedDevice != null && !savedDevice.isEmpty()) {
            audioDeviceCombo.setSelectedItem(savedDevice);
        } else {
            audioDeviceCombo.setSelectedIndex(0);
        }
        panel.add(audioDeviceCombo, gbc);

        return panel;
    }

    private JPanel createDataPanel(AppConfig cfg) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        int row = 0;

        // API URL
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("API URL:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        apiOriginField = new JTextField(cfg.getApiOrigin());
        panel.add(apiOriginField, gbc);

        // API Key
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("API Key:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        apiKeyField = new JPasswordField(cfg.getApiKey());
        panel.add(apiKeyField, gbc);

        // Vosk URL
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Vosk Service URL:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        voskField = new JTextField(cfg.getVoskOrigin());
        panel.add(voskField, gbc);

        // TTS URL
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("TTS Service URL:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        ttsField = new JTextField(cfg.getTtsOrigin());
        panel.add(ttsField, gbc);

        // --- Разделитель ---
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2; gbc.weightx = 1;
        panel.add(new JSeparator(), gbc);

        // Import/Export
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 1; gbc.weightx = 0;
        panel.add(new JLabel("Data Management:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;

        JPanel dataActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JButton importBtn = new JButton("Import...");
        JButton exportBtn = new JButton("Export...");
        JButton deleteBtn = new JButton("Delete All");
        deleteBtn.setForeground(Color.RED);

        importBtn.addActionListener(e -> JOptionPane.showMessageDialog(this, "Import not implemented yet"));
        exportBtn.addActionListener(e -> JOptionPane.showMessageDialog(this, "Export not implemented yet"));
        deleteBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "Delete all chats?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                ru.miacomsoft.api.store.SessionStore.getInstance().clearAll();
            }
        });

        dataActions.add(importBtn);
        dataActions.add(exportBtn);
        dataActions.add(deleteBtn);
        panel.add(dataActions, gbc);

        return panel;
    }
}