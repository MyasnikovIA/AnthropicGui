package ru.miacomsoft.api.ui;

import ru.miacomsoft.api.AppConfig;
import ru.miacomsoft.api.api.AnthropicClient;
import ru.miacomsoft.api.model.Attachment;
import ru.miacomsoft.api.model.Message;
import ru.miacomsoft.api.model.Session;
import ru.miacomsoft.api.store.SessionStore;
import ru.miacomsoft.api.util.SpeechService;
import ru.miacomsoft.api.util.TextUtils;
import ru.miacomsoft.api.util.VoiceRecorder;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ChatPanel extends JPanel {

    private JPanel chatContainer;
    private JScrollPane scrollPane;
    private JTextArea inputArea;
    private JButton sendBtn;
    private JButton attachBtn;
    private JButton micBtn;
    private JButton stopAudioBtn;

    private JToggleButton deepThinkBtn;
    private JToggleButton searchBtn;
    private JToggleButton autoReadBtn;

    private JPanel attachmentsPanel;
    private List<Attachment> pendingAttachments = new ArrayList<>();

    private AnthropicClient client;
    private VoiceRecorder recorder = new VoiceRecorder();
    private final SessionStore store = SessionStore.getInstance();

    private Message currentAssistantMessage = null;
    private MessagePanel currentAssistantPanel = null;

    private Timer audioMonitorTimer;

    public ChatPanel() {
        this.client = new AnthropicClient();
        setLayout(new BorderLayout());
        initUI();

        store.onActiveSessionChanged(this::renderCurrentSession);
        renderCurrentSession();

        audioMonitorTimer = new Timer(500, e -> {
            stopAudioBtn.setVisible(SpeechService.isPlaying());
        });
        audioMonitorTimer.start();
    }

    private void initUI() {
        chatContainer = new JPanel();
        chatContainer.setLayout(new BoxLayout(chatContainer, BoxLayout.Y_AXIS));
        chatContainer.setBackground(new Color(30, 30, 30));

        scrollPane = new JScrollPane(chatContainer);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        JPanel inputWrapper = new JPanel(new BorderLayout());
        inputWrapper.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        attachmentsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        attachmentsPanel.setVisible(false);
        inputWrapper.add(attachmentsPanel, BorderLayout.NORTH);

        inputArea = new JTextArea(3, 20);
        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);
        inputArea.setFont(new Font("SansSerif", Font.PLAIN, 15));
        inputArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(80, 80, 80), 1, true),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        inputArea.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                if (evt.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER && !evt.isShiftDown()) {
                    evt.consume();
                    sendMessage();
                }
            }
        });

        JPanel toolsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        toolsPanel.setOpaque(false);

        deepThinkBtn = createToggle("DeepThink", AppConfig.getInstance().isDeepThink());
        searchBtn = createToggle("Search", AppConfig.getInstance().isSearch());
        autoReadBtn = createToggle("autoRead", AppConfig.getInstance().isAutoRead());

        stopAudioBtn = new JButton("⏹️ Stop Audio");
        stopAudioBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        stopAudioBtn.setForeground(Color.RED);
        stopAudioBtn.setFocusPainted(false);
        stopAudioBtn.setVisible(false);
        stopAudioBtn.addActionListener(e -> {
            SpeechService.stop();
            stopAudioBtn.setVisible(false);
        });

        toolsPanel.add(deepThinkBtn);
        toolsPanel.add(searchBtn);
        toolsPanel.add(autoReadBtn);
        toolsPanel.add(stopAudioBtn);

        micBtn = new JButton("🎤");
        micBtn.setFont(new Font("SansSerif", Font.PLAIN, 18));
        micBtn.setFocusPainted(false);
        micBtn.setContentAreaFilled(false);
        micBtn.setToolTipText("Voice input");
        micBtn.addActionListener(this::toggleMic);

        attachBtn = new JButton("📎");
        attachBtn.setFont(new Font("SansSerif", Font.PLAIN, 18));
        attachBtn.setFocusPainted(false);
        attachBtn.setContentAreaFilled(false);
        attachBtn.setToolTipText("Attach file");
        attachBtn.addActionListener(this::chooseFile);

        sendBtn = new JButton("Send");
        sendBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setBackground(new Color(57, 100, 254));
        sendBtn.setFocusPainted(false);
        sendBtn.addActionListener(e -> sendMessage());

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        rightPanel.setOpaque(false);
        rightPanel.add(micBtn);
        rightPanel.add(attachBtn);
        rightPanel.add(sendBtn);

        JPanel bottomControlPanel = new JPanel(new BorderLayout());
        bottomControlPanel.setOpaque(false);
        bottomControlPanel.add(toolsPanel, BorderLayout.WEST);
        bottomControlPanel.add(rightPanel, BorderLayout.EAST);

        JPanel textAreaBox = new JPanel(new BorderLayout());
        textAreaBox.add(new JScrollPane(inputArea), BorderLayout.CENTER);
        textAreaBox.add(bottomControlPanel, BorderLayout.SOUTH);

        inputWrapper.add(textAreaBox, BorderLayout.CENTER);
        add(inputWrapper, BorderLayout.SOUTH);
    }

    private JToggleButton createToggle(String text, boolean selected) {
        JToggleButton btn = new JToggleButton(text, selected);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btn.setBackground(selected ? new Color(200, 220, 255) : new Color(240, 240, 240));
        btn.setForeground(selected ? new Color(0, 80, 200) : Color.BLACK);

        btn.addActionListener(e -> {
            boolean isSelected = btn.isSelected();
            btn.setBackground(isSelected ? new Color(200, 220, 255) : new Color(240, 240, 240));
            btn.setForeground(isSelected ? new Color(0, 80, 200) : Color.BLACK);

            if (btn == deepThinkBtn) AppConfig.getInstance().setDeepThink(isSelected);
            else if (btn == searchBtn) AppConfig.getInstance().setSearch(isSelected);
            else if (btn == autoReadBtn) AppConfig.getInstance().setAutoRead(isSelected);
            AppConfig.getInstance().save();
        });
        return btn;
    }

    private void toggleMic(ActionEvent e) {
        if (micBtn.getText().equals("🎤")) {
            try {
                String deviceName = AppConfig.getInstance().getAudioDeviceName();
                recorder.startRecording(deviceName);

                micBtn.setText("⏹️");
                micBtn.setForeground(Color.RED);
                inputArea.setEnabled(false);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка доступа к микрофону: " + ex.getMessage());
            }
        } else {
            micBtn.setText("🎤");
            micBtn.setForeground(Color.BLACK);
            inputArea.setEnabled(true);

            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    byte[] wav = recorder.stopRecordingAndGetWav();
                    if (wav == null) return null;
                    return client.transcribe(wav);
                }

                @Override
                protected void done() {
                    try {
                        String text = get();
                        if (text == null || text.trim().isEmpty()) {
                            JOptionPane.showMessageDialog(ChatPanel.this,
                                    "Речь не распознана.", "Внимание", JOptionPane.WARNING_MESSAGE);
                        } else {
                            inputArea.append(text + " ");
                        }
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        JOptionPane.showMessageDialog(ChatPanel.this,
                                "Ошибка распознавания: " + cause.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        }
    }

    private void chooseFile(ActionEvent e) {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new FileNameExtensionFilter("Images & Documents",
                "jpg", "jpeg", "png", "gif", "webp", "pdf", "txt", "md", "json", "csv"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            for (File file : chooser.getSelectedFiles()) {
                String name = file.getName().toLowerCase();
                boolean isImage = name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                        name.endsWith(".png") || name.endsWith(".gif") || name.endsWith(".webp");

                Attachment att = new Attachment(file, isImage);
                att.setUploading(true);
                pendingAttachments.add(att);
                updateAttachmentsUI();

                client.uploadFile(att,
                        serverId -> {
                            att.setServerId(serverId);
                            att.setUploading(false);
                            SwingUtilities.invokeLater(this::updateAttachmentsUI);
                        },
                        error -> {
                            att.setUploading(false);
                            att.setError(error.getMessage());
                            SwingUtilities.invokeLater(this::updateAttachmentsUI);
                        }
                );
            }
        }
    }

    private void updateAttachmentsUI() {
        attachmentsPanel.removeAll();
        if (pendingAttachments.isEmpty()) {
            attachmentsPanel.setVisible(false);
            return;
        }
        attachmentsPanel.setVisible(true);

        for (Attachment att : pendingAttachments) {
            JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 2));
            chip.setBackground(new Color(60, 60, 60));
            chip.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

            String status = att.isUploading() ? "⏳ " : (att.getError() != null ? "❌ " : "📄 ");
            JLabel label = new JLabel(status + att.getFile().getName());
            label.setForeground(Color.LIGHT_GRAY);
            chip.add(label);

            JButton removeBtn = new JButton("x");
            removeBtn.setMargin(new Insets(0, 2, 0, 2));
            removeBtn.setFocusPainted(false);
            removeBtn.setContentAreaFilled(false);
            removeBtn.setForeground(Color.GRAY);
            removeBtn.addActionListener(e -> {
                pendingAttachments.remove(att);
                updateAttachmentsUI();
            });
            chip.add(removeBtn);

            attachmentsPanel.add(chip);
        }
        attachmentsPanel.revalidate();
        attachmentsPanel.repaint();
    }

    private void sendMessage() {
        String text = inputArea.getText().trim();
        if (text.isEmpty() && pendingAttachments.isEmpty()) return;

        boolean anyUploading = pendingAttachments.stream().anyMatch(Attachment::isUploading);
        if (anyUploading) {
            JOptionPane.showMessageDialog(this, "Please wait for files to finish uploading.");
            return;
        }

        inputArea.setText("");
        setInputEnabled(false);

        List<Attachment> toSend = new ArrayList<>();
        for (Attachment att : pendingAttachments) {
            if (att.getServerId() != null) toSend.add(att);
        }

        StringBuilder displayText = new StringBuilder();
        for (Attachment a : toSend) {
            displayText.append(a.isImage() ? "🖼️ " : "📎 ").append(a.getFile().getName()).append("\n");
        }
        if (!text.isEmpty()) {
            if (displayText.length() > 0) displayText.append("\n");
            displayText.append(text);
        }

        Session session = store.getActiveSession();
        Message userMsg = new Message(Message.Role.USER, displayText.toString());
        session.addMessage(userMsg);
        addMessagePanelToUi(userMsg);

        pendingAttachments.clear();
        updateAttachmentsUI();

        startGeneration(text, toSend, session);
    }

    private void regenerateMessage(Message assistantMessage) {
        Session session = store.getActiveSession();
        List<Message> msgs = session.getMessages();
        int index = msgs.indexOf(assistantMessage);
        if (index <= 0) return;
        Message userMsg = msgs.get(index - 1);
        if (userMsg.getRole() != Message.Role.USER) return;

        while (msgs.size() > index) {
            msgs.remove(msgs.size() - 1);
        }

        renderCurrentSession();

        String text = userMsg.getContent();
        if (text.contains("\n\n")) {
            text = text.substring(text.lastIndexOf("\n\n") + 2);
        }

        setInputEnabled(false);
        startGeneration(text, new ArrayList<>(), session);
    }

    private void startGeneration(String text, List<Attachment> attachments, Session session) {
        currentAssistantMessage = new Message(Message.Role.ASSISTANT, "");
        session.addMessage(currentAssistantMessage);
        currentAssistantPanel = addMessagePanelToUi(currentAssistantMessage);

        client.sendMessageStream(
                text,
                attachments,
                delta -> {
                    currentAssistantMessage.appendContent(delta);
                    SwingUtilities.invokeLater(() -> {
                        currentAssistantPanel.updateText(currentAssistantMessage.getContent());
                        scrollToBottom();
                    });
                },
                () -> {
                    SwingUtilities.invokeLater(() -> {
                        setInputEnabled(true);
                        inputArea.requestFocus();
                        store.saveToDisk();

                        if (autoReadBtn.isSelected() && !currentAssistantMessage.getContent().isEmpty()) {
                            String plainText = TextUtils.extractPlainText(currentAssistantMessage.getContent());
                            SpeechService.speak(plainText, null);
                            stopAudioBtn.setVisible(true);
                        }
                    });
                },
                error -> {
                    SwingUtilities.invokeLater(() -> {
                        currentAssistantMessage.appendContent("\n\n**Error:** " + error.getMessage());
                        currentAssistantPanel.updateText(currentAssistantMessage.getContent());
                        scrollToBottom();
                        setInputEnabled(true);
                    });
                }
        );
    }

    private void setInputEnabled(boolean enabled) {
        inputArea.setEnabled(enabled);
        sendBtn.setEnabled(enabled);
        attachBtn.setEnabled(enabled);
        micBtn.setEnabled(enabled);
        deepThinkBtn.setEnabled(enabled);
        searchBtn.setEnabled(enabled);
        autoReadBtn.setEnabled(enabled);
    }

    private void renderCurrentSession() {
        chatContainer.removeAll();
        Session session = store.getActiveSession();

        if (session.getMessages().isEmpty()) {
            JLabel emptyLabel = new JLabel("How can I help you?", SwingConstants.CENTER);
            emptyLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
            emptyLabel.setForeground(new Color(150, 150, 150));
            emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

            chatContainer.add(Box.createVerticalStrut(100));
            chatContainer.add(emptyLabel);
        } else {
            for (Message msg : session.getMessages()) {
                MessagePanel panel = new MessagePanel(msg, () -> regenerateMessage(msg));
                // Выравниваем по левому краю, чтобы панель заняла всю ширину
                panel.setAlignmentX(Component.LEFT_ALIGNMENT);
                chatContainer.add(panel);
            }
        }

        chatContainer.add(Box.createVerticalGlue());
        chatContainer.revalidate();
        chatContainer.repaint();
        scrollToBottom();
    }

    /**
     * Освобождает ресурсы микрофона и аудио при закрытии приложения.
     */
    public void cleanup() {
        if (recorder != null) {
            recorder.cancel(); // Останавливаем запись, если она идет
        }
        SpeechService.stop();  // Останавливаем озвучку
        if (audioMonitorTimer != null) {
            audioMonitorTimer.stop();
        }
    }

    private MessagePanel addMessagePanelToUi(Message msg) {
        if (chatContainer.getComponentCount() == 2 && chatContainer.getComponent(1) instanceof JLabel) {
            chatContainer.removeAll();
        }
        if (chatContainer.getComponentCount() > 0 &&
                chatContainer.getComponent(chatContainer.getComponentCount() - 1) instanceof Box.Filler) {
            chatContainer.remove(chatContainer.getComponentCount() - 1);
        }

        MessagePanel panel = new MessagePanel(msg, () -> regenerateMessage(msg));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        chatContainer.add(panel);
        chatContainer.add(Box.createVerticalGlue());

        chatContainer.revalidate();
        chatContainer.repaint();
        scrollToBottom();

        return panel;
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }
}