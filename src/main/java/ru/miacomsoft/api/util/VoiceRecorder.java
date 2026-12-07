package ru.miacomsoft.api.util;

import javax.sound.sampled.*;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

public class VoiceRecorder {
    private static final int SAMPLE_RATE = 16000;
    private TargetDataLine line;
    private ByteArrayOutputStream pcmBuffer;
    private boolean isRecording = false;
    private Thread captureThread;

    public static List<Mixer.Info> getAvailableInputDevices() {
        List<Mixer.Info> result = new ArrayList<>();
        Mixer.Info[] mixers = AudioSystem.getMixerInfo();
        for (Mixer.Info mixerInfo : mixers) {
            Mixer mixer = AudioSystem.getMixer(mixerInfo);
            if (mixer.getTargetLineInfo().length > 0) {
                result.add(mixerInfo);
            }
        }
        return result;
    }

    public void startRecording(String deviceName) throws LineUnavailableException {
        if (isRecording) return;

        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

        Mixer.Info selectedMixerInfo = null;
        if (deviceName != null && !deviceName.isEmpty()) {
            for (Mixer.Info m : getAvailableInputDevices()) {
                if (m.getName().equals(deviceName)) {
                    selectedMixerInfo = m;
                    break;
                }
            }
        }

        if (selectedMixerInfo != null) {
            Mixer mixer = AudioSystem.getMixer(selectedMixerInfo);
            if (mixer.isLineSupported(info)) {
                line = (TargetDataLine) mixer.getLine(info);
            } else {
                throw new LineUnavailableException("Выбранное устройство не поддерживает формат 16kHz mono");
            }
        } else {
            line = (TargetDataLine) AudioSystem.getLine(info);
        }

        line.open(format);
        line.start();

        pcmBuffer = new ByteArrayOutputStream();
        isRecording = true;

        captureThread = new Thread(() -> {
            byte[] buffer = new byte[4096];
            while (isRecording) {
                int bytesRead = line.read(buffer, 0, buffer.length);
                if (bytesRead > 0) {
                    pcmBuffer.write(buffer, 0, bytesRead);
                }
            }
        });

        // ДЕЛАЕМ ПОТОК ДЕМОНОМ
        captureThread.setDaemon(true);
        captureThread.start();
    }

    public void cancel() {
        isRecording = false;
        if (line != null) {
            line.stop();
            line.close();
            line = null;
        }
    }

    public byte[] stopRecordingAndGetWav() {
        if (!isRecording) return null;
        isRecording = false;

        if (line != null) {
            line.stop();
            line.close();
        }

        if (captureThread != null) {
            try { captureThread.join(500); } catch (InterruptedException ignored) {}
        }

        byte[] pcmData = pcmBuffer.toByteArray();
        if (pcmData.length == 0) return null;

        return encodeToWav(pcmData);
    }

    private byte[] encodeToWav(byte[] pcmData) {
        int length = pcmData.length;
        byte[] wav = new byte[length + 44];

        System.arraycopy("RIFF".getBytes(), 0, wav, 0, 4);
        wav[4] = (byte) (length + 36);
        wav[5] = (byte) ((length + 36) >> 8);
        wav[6] = (byte) ((length + 36) >> 16);
        wav[7] = (byte) ((length + 36) >> 24);
        System.arraycopy("WAVE".getBytes(), 0, wav, 8, 4);

        System.arraycopy("fmt ".getBytes(), 0, wav, 12, 4);
        wav[16] = 16; wav[17] = 0; wav[18] = 0; wav[19] = 0;
        wav[20] = 1; wav[21] = 0;
        wav[22] = 1; wav[23] = 0;
        wav[24] = (byte) SAMPLE_RATE; wav[25] = (byte) (SAMPLE_RATE >> 8);
        wav[26] = (byte) (SAMPLE_RATE >> 16); wav[27] = (byte) (SAMPLE_RATE >> 24);
        int byteRate = SAMPLE_RATE * 2;
        wav[28] = (byte) byteRate; wav[29] = (byte) (byteRate >> 8);
        wav[30] = (byte) (byteRate >> 16); wav[31] = (byte) (byteRate >> 24);
        wav[32] = 2; wav[33] = 0;
        wav[34] = 16; wav[35] = 0;

        System.arraycopy("data".getBytes(), 0, wav, 36, 4);
        wav[40] = (byte) length; wav[41] = (byte) (length >> 8);
        wav[42] = (byte) (length >> 16); wav[43] = (byte) (length >> 24);

        System.arraycopy(pcmData, 0, wav, 44, length);
        return wav;
    }
}