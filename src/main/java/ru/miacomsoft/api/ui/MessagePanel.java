package ru.miacomsoft.api.ui;

import ru.miacomsoft.api.model.Message;
import ru.miacomsoft.api.util.MarkdownRenderer;
import ru.miacomsoft.api.util.SpeechService;
import ru.miacomsoft.api.util.TextUtils;

import javax.swing.*;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

public class MessagePanel extends JPanel {

    private final Message message;
    private final JTextPane textPane;
    private final Runnable onRegenerate;

    public MessagePanel(Message message, Runnable onRegenerate) {
        this.message = message;
        this.onRegenerate = onRegenerate;

        setLayout(new BorderLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 16, 4, 16));

        JPanel card = new JPanel(new BorderLayout());
        card.putClientProperty("JComponent.roundRect", true);
        card.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        Color bgColor = message.getRole() == Message.Role.USER
                ? new Color(45, 65, 100)
                : new Color(40, 40, 40);
        card.setBackground(bgColor);

        textPane = new JTextPane();
        textPane.setEditable(false);
        textPane.setContentType("text/html");
        textPane.setEditorKit(new HTMLEditorKit());
        textPane.setBackground(bgColor);
        textPane.setBorder(null);

        updateText(message.getContent());
        card.add(textPane, BorderLayout.CENTER);

        if (message.getRole() == Message.Role.ASSISTANT) {
            JPanel actionsPanel = createActionsPanel();
            card.add(actionsPanel, BorderLayout.SOUTH);
        }

        add(card, BorderLayout.CENTER);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    public void updateText(String newText) {
        // Выравнивание текста: вправо для пользователя, влево для ассистента
        String align = message.getRole() == Message.Role.USER ? "text-align: right;" : "text-align: left;";

        String html = "<html><head><style>"
                + "body { font-family: sans-serif; margin: 0; padding: 0; " + align + " }"
                + "</style></head><body>"
                + MarkdownRenderer.toHtml(newText)
                + "</body></html>";

        textPane.setText(html);
    }

    private JPanel createActionsPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

        JButton copyBtn = createIconButton("📋", "Copy");
        copyBtn.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(message.getContent()), null);
            copyBtn.setText("✔️");
            new Timer(1000, ev -> copyBtn.setText("📋")).start();
        });

        JButton speakBtn = createIconButton("🔊", "Read aloud");
        speakBtn.addActionListener(e -> {
            if (!SpeechService.isPlaying()) {
                String plainText = TextUtils.extractPlainText(message.getContent());
                SpeechService.speak(plainText, () -> speakBtn.setText("🔊"));
                speakBtn.setText("⏹️");
            } else {
                SpeechService.stop();
                speakBtn.setText("🔊");
            }
        });

        JButton regenBtn = createIconButton("🔄", "Regenerate");
        regenBtn.addActionListener(e -> {
            if (onRegenerate != null) onRegenerate.run();
        });

        panel.add(copyBtn);
        panel.add(speakBtn);
        panel.add(regenBtn);

        return panel;
    }
    
    private JButton createIconButton(String icon, String tooltip) {
        JButton btn = new JButton(icon);
        btn.setToolTipText(tooltip);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        btn.setForeground(Color.LIGHT_GRAY);
        return btn;
    }
}