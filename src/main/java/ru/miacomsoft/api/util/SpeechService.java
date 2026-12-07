package ru.miacomsoft.api.util;

import org.json.JSONObject;
import ru.miacomsoft.api.AppConfig;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.swing.*;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class SpeechService {

    private static SourceDataLine currentLine = null;
    private static volatile boolean playing = false;
    private static Thread audioThread = null;

    public static boolean isPlaying() {
        return playing;
    }

    public static void stop() {
        playing = false;
        if (currentLine != null) {
            currentLine.stop();
            currentLine.close();
            currentLine = null;
        }
        if (audioThread != null) {
            audioThread.interrupt();
            audioThread = null;
        }
    }

    public static void speak(String text, Runnable onComplete) {
        stop();
        playing = true;

        audioThread = new Thread(() -> {
            try {
                AppConfig cfg = AppConfig.getInstance();
                JSONObject body = new JSONObject();
                body.put("text", text);
                body.put("voice_id", cfg.getTtsVoice());
                body.put("format", "pcm");
                body.put("filter_markdown", true);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(cfg.getTtsOrigin() + "/v1/tools/tts"))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + cfg.getApiKey())
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                        .build();

                HttpClient client = HttpClient.newHttpClient();
                HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

                if (response.statusCode() != 200) {
                    System.err.println("TTS error: HTTP " + response.statusCode());
                    playing = false;
                    return;
                }

                AudioFormat format = new AudioFormat(24000, 16, 1, true, false);
                currentLine = AudioSystem.getSourceDataLine(format);
                currentLine.open(format);
                currentLine.start();

                try (InputStream is = response.body()) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = is.read(buffer)) != -1 && playing && currentLine != null) {
                        currentLine.write(buffer, 0, bytesRead);
                    }
                }

                if (currentLine != null && playing) {
                    currentLine.drain();
                    currentLine.stop();
                    currentLine.close();
                    currentLine = null;
                }
            } catch (Exception e) {
                System.err.println("Ошибка воспроизведения: " + e.getMessage());
            } finally {
                playing = false;
                if (onComplete != null) SwingUtilities.invokeLater(onComplete);
            }
        });

        // ДЕЛАЕМ ПОТОК ДЕМОНОМ
        audioThread.setDaemon(true);
        audioThread.start();
    }
}