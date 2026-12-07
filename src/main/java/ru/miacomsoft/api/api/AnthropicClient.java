package ru.miacomsoft.api.api;

import org.json.JSONArray;
import org.json.JSONObject;
import ru.miacomsoft.api.AppConfig;
import ru.miacomsoft.api.model.Attachment;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class AnthropicClient {

    private final HttpClient client;

    public AnthropicClient() {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    // ============================================================
    //  1. Распознавание речи (Vosk API)
    // ============================================================
    public String transcribe(byte[] wavData) throws IOException, InterruptedException {
        AppConfig cfg = AppConfig.getInstance();
        String boundary = "----WebKitFormBoundary" + UUID.randomUUID().toString().replace("-", "");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.write("Content-Disposition: form-data; name=\"file\"; filename=\"recording.wav\"\r\n".getBytes(StandardCharsets.UTF_8));
        out.write("Content-Type: audio/wav\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        out.write(wavData);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
        out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(cfg.getVoskOrigin() + "/v1/tools/asr"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Authorization", "Bearer " + cfg.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            JSONObject json = new JSONObject(response.body());
            return json.optString("text", "");
        } else {
            throw new IOException("ASR error: HTTP " + response.statusCode());
        }
    }

    // ============================================================
    //  2. Загрузка файла (Files API)
    // ============================================================
    public void uploadFile(Attachment attachment, Consumer<String> onSuccess, Consumer<Throwable> onError) {
        AppConfig cfg = AppConfig.getInstance();
        String boundary = "----WebKitFormBoundary" + UUID.randomUUID().toString().replace("-", "");

        try {
            byte[] fileBytes = Files.readAllBytes(attachment.getFile().toPath());
            byte[] body = buildMultipartBody(boundary, attachment, fileBytes);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(cfg.getApiOrigin() + "/anthropic/v1/files"))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .header("x-api-key", cfg.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();

            client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() == 200) {
                            JSONObject json = new JSONObject(response.body());
                            onSuccess.accept(json.getString("id"));
                        } else {
                            onError.accept(new RuntimeException("HTTP " + response.statusCode() + ": " + response.body()));
                        }
                    })
                    .exceptionally(t -> {
                        onError.accept(t);
                        return null;
                    });
        } catch (IOException e) {
            onError.accept(e);
        }
    }

    private byte[] buildMultipartBody(String boundary, Attachment attachment, byte[] fileBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        if (!attachment.isImage()) {
            out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write("Content-Disposition: form-data; name=\"purpose\"\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            out.write("user_data\r\n".getBytes(StandardCharsets.UTF_8));
        }

        out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        String fileName = attachment.getFile().getName();
        out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n").getBytes(StandardCharsets.UTF_8));

        String mime = attachment.isImage() ? "image/jpeg" : "application/octet-stream";
        out.write(("Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));

        out.write(fileBytes);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
        out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        return out.toByteArray();
    }

    // ============================================================
    //  3. Отправка сообщения (Chat API)
    // ============================================================
    public void sendMessageStream(String userMessage, List<Attachment> attachments,
                                  Consumer<String> onDelta,
                                  Runnable onComplete,
                                  Consumer<Throwable> onError) {

        AppConfig cfg = AppConfig.getInstance();

        JSONObject body = new JSONObject();
        body.put("model", cfg.getModel());
        body.put("system", cfg.getSystemPrompt());
        body.put("stream", true);
        body.put("max_tokens", 4096);
        body.put("temperature", cfg.getTemperature());

        if (cfg.isDeepThink()) {
            body.put("thinking", new JSONObject().put("type", "enabled"));
        }

        JSONArray tools = new JSONArray();
        if (cfg.isSearch()) {
            tools.put(new JSONObject().put("type", "deepseek_web_search").put("name", "deepseek_web_search"));
        }
        tools.put(new JSONObject().put("type", "deepseek_read_url").put("name", "deepseek_read_url"));
        body.put("tools", tools);

        JSONArray contentArray = new JSONArray();
        if (attachments != null) {
            for (Attachment att : attachments) {
                if (att.getServerId() != null) {
                    contentArray.put(new JSONObject()
                            .put("type", att.isImage() ? "image" : "document")
                            .put("source", new JSONObject()
                                    .put("type", "file")
                                    .put("file_id", att.getServerId())));
                }
            }
        }
        if (userMessage != null && !userMessage.isEmpty()) {
            contentArray.put(new JSONObject().put("type", "text").put("text", userMessage));
        }

        JSONArray messages = new JSONArray();
        messages.put(new JSONObject().put("role", "user").put("content", contentArray));
        body.put("messages", messages);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(cfg.getApiOrigin() + "/anthropic/v1/messages"))
                .header("Content-Type", "application/json")
                .header("x-api-key", cfg.getApiKey())
                .header("anthropic-beta", "files-api-2025-04-14")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        client.sendAsync(request, HttpResponse.BodyHandlers.ofLines())
                .thenAccept(response -> {
                    if (response.statusCode() != 200) {
                        onError.accept(new RuntimeException("HTTP error: " + response.statusCode()));
                        return;
                    }

                    response.body().forEach(line -> {
                        if (line.startsWith("data: ")) {
                            String jsonStr = line.substring(6).trim();
                            if (jsonStr.isEmpty()) return;

                            try {
                                JSONObject event = new JSONObject(jsonStr);
                                String type = event.optString("type");

                                if ("content_block_delta".equals(type)) {
                                    JSONObject delta = event.optJSONObject("delta");
                                    if (delta != null && "text_delta".equals(delta.optString("type"))) {
                                        onDelta.accept(delta.optString("text"));
                                    }
                                } else if ("message_stop".equals(type)) {
                                    onComplete.run();
                                }
                            } catch (Exception ignored) {}
                        }
                    });
                })
                .exceptionally(throwable -> {
                    onError.accept(throwable);
                    return null;
                });
    }
}