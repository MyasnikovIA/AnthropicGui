package ru.miacomsoft.api.util;

public class TextUtils {

    /**
     * Очищает Markdown-текст от блоков кода, таблиц и разметки,
     * оставляя только чистый текст для TTS.
     */
    public static String extractPlainText(String markdown) {
        if (markdown == null || markdown.isEmpty()) return "";

        return markdown
                // Удаляем блоки кода ```
                .replaceAll("(?s)```.*?```", "")
                // Удаляем инлайн-код `...`
                .replaceAll("`[^`]*`", "")
                // Удаляем строки таблиц (начинающиеся и заканчивающиеся на |)
                .replaceAll("(?m)^\\|.*\\|$", "")
                // Удаляем Markdown-ссылки [текст](url) -> текст
                .replaceAll("\\[(.*?)\\]\\(.*?\\)", "$1")
                // Удаляем заголовки (#, ##, ###)
                .replaceAll("(?m)^#+\\s+", "")
                // Удаляем жирный шрифт и курсив (*, **, _)
                .replaceAll("[*_]", "")
                // Удаляем цитаты (>)
                .replaceAll("(?m)^>\\s+", "")
                // Схлопываем лишние переносы строк и пробелы
                .replaceAll("\\n{2,}", "\n")
                .replaceAll("[ \\t]{2,}", " ")
                .trim();
    }
}