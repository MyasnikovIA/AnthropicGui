package ru.miacomsoft.api;

import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class AppConfig {
    private static AppConfig instance;
    private static final Path CONFIG_PATH = Paths.get("app_config.json");

    private String apiOrigin = "http://127.0.0.1:8082";
    private String apiKey = "local-dev";
    private String voskOrigin = "http://127.0.0.1:8087";
    private String ttsOrigin = "http://127.0.0.1:8086";
    private String model = "deepseek-flash";
    private double temperature = 0.7;
    private String systemPrompt = "该助手为DeepSeek，由深度求索公司创造。";
    private String ttsVoice = "stella";

    // Имя выбранного аудиоустройства (пустая строка = устройство по умолчанию)
    private String audioDeviceName = "";

    // Флаги
    private boolean deepThink = false;
    private boolean search = false;
    private boolean autoRead = false;

    private AppConfig() {}

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }
        try {
            String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
            JSONObject obj = new JSONObject(raw);
            apiOrigin = obj.optString("apiOrigin", apiOrigin);
            apiKey = obj.optString("apiKey", apiKey);
            voskOrigin = obj.optString("voskOrigin", voskOrigin);
            ttsOrigin = obj.optString("ttsOrigin", ttsOrigin);
            model = obj.optString("model", model);
            temperature = obj.optDouble("temperature", temperature);
            systemPrompt = obj.optString("systemPrompt", systemPrompt);
            ttsVoice = obj.optString("ttsVoice", ttsVoice);
            audioDeviceName = obj.optString("audioDeviceName", audioDeviceName);
            deepThink = obj.optBoolean("deepThink", deepThink);
            search = obj.optBoolean("search", search);
            autoRead = obj.optBoolean("autoRead", autoRead);
        } catch (Exception e) {
            System.err.println("Ошибка загрузки конфига: " + e.getMessage());
        }
    }

    public void save() {
        try {
            JSONObject obj = new JSONObject();
            obj.put("apiOrigin", apiOrigin);
            obj.put("apiKey", apiKey);
            obj.put("voskOrigin", voskOrigin);
            obj.put("ttsOrigin", ttsOrigin);
            obj.put("model", model);
            obj.put("temperature", temperature);
            obj.put("systemPrompt", systemPrompt);
            obj.put("ttsVoice", ttsVoice);
            obj.put("audioDeviceName", audioDeviceName);
            obj.put("deepThink", deepThink);
            obj.put("search", search);
            obj.put("autoRead", autoRead);
            Files.writeString(CONFIG_PATH, obj.toString(2), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Ошибка сохранения конфига: " + e.getMessage());
        }
    }

    // Геттеры и сеттеры
    public String getApiOrigin() { return apiOrigin; }
    public void setApiOrigin(String apiOrigin) { this.apiOrigin = apiOrigin; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getVoskOrigin() { return voskOrigin; }
    public void setVoskOrigin(String voskOrigin) { this.voskOrigin = voskOrigin; }
    public String getTtsOrigin() { return ttsOrigin; }
    public void setTtsOrigin(String ttsOrigin) { this.ttsOrigin = ttsOrigin; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
    public String getTtsVoice() { return ttsVoice; }
    public void setTtsVoice(String ttsVoice) { this.ttsVoice = ttsVoice; }
    public String getAudioDeviceName() { return audioDeviceName; }
    public void setAudioDeviceName(String audioDeviceName) { this.audioDeviceName = audioDeviceName; }
    public boolean isDeepThink() { return deepThink; }
    public void setDeepThink(boolean deepThink) { this.deepThink = deepThink; }
    public boolean isSearch() { return search; }
    public void setSearch(boolean search) { this.search = search; }
    public boolean isAutoRead() { return autoRead; }
    public void setAutoRead(boolean autoRead) { this.autoRead = autoRead; }
}