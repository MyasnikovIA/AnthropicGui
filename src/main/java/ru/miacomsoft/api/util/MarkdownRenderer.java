package ru.miacomsoft.api.util;

public class MarkdownRenderer {

    private static final int MAX_LINE_LENGTH = 220;

    public static String toHtml(String markdown) {
        if (markdown == null || markdown.isEmpty()) return "";

        String text = markdown
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");

        StringBuilder html = new StringBuilder();
        boolean inCodeBlock = false;
        String[] lines = text.split("\n");
        boolean inTable = false;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];

            // --- Блоки кода (не трогаем переносы внутри кода) ---
            if (line.trim().startsWith("```")) {
                if (inCodeBlock) {
                    html.append("</pre>\n");
                } else {
                    html.append("<pre style='background-color: #1E1E1E; padding: 8px; font-family: monospace; color: #A5D6FF; border: 1px solid #444; white-space: pre-wrap;'>\n");
                }
                inCodeBlock = !inCodeBlock;
                continue;
            }

            if (inCodeBlock) {
                html.append(line).append("\n");
                continue;
            }

            // --- Таблицы ---
            if (line.trim().startsWith("|") && line.trim().endsWith("|")) {
                if (line.matches("^\\|[-:| ]+\\|$")) continue;

                if (!inTable) {
                    html.append("<table border='1' cellspacing='0' cellpadding='4' style='border-collapse: collapse; margin: 8px 0; color: #E0E0E0; border-color: #555; width: 100%; table-layout: fixed;'>\n");
                    inTable = true;
                }

                String[] cells = line.split("\\|");
                html.append("<tr>");
                for (int j = 1; j < cells.length - 1; j++) {
                    String cell = cells[j].trim();
                    // Обрезаем слишком длинные слова в таблице
                    String wrappedCell = wrapLongText(cell, MAX_LINE_LENGTH / Math.max(1, cells.length - 2));
                    html.append("<td style='padding: 4px; border: 1px solid #555; word-wrap: break-word;'>")
                            .append(formatInline(wrappedCell))
                            .append("</td>");
                }
                html.append("</tr>\n");
                continue;
            } else if (inTable) {
                html.append("</table>\n");
                inTable = false;
            }

            // --- Заголовки ---
            if (line.startsWith("### ")) {
                html.append("<h3 style='color: #E0E0E0; margin-top: 12px; margin-bottom: 4px;'>").append(line.substring(4)).append("</h3>");
            } else if (line.startsWith("## ")) {
                html.append("<h2 style='color: #E0E0E0; margin-top: 12px; margin-bottom: 4px;'>").append(line.substring(3)).append("</h2>");
            } else if (line.startsWith("# ")) {
                html.append("<h1 style='color: #E0E0E0; margin-top: 12px; margin-bottom: 4px;'>").append(line.substring(2)).append("</h1>");
            }
            // --- Списки ---
            else if (line.trim().startsWith("- ") || line.trim().startsWith("* ")) {
                String content = line.trim().substring(2);
                String wrapped = wrapLongText(content, MAX_LINE_LENGTH - 10); // -10 на отступы
                html.append("<p style='color: #E0E0E0; margin: 2px 0;'>&bull; ").append(formatInline(wrapped)).append("</p>");
            }
            // --- Обычный текст ---
            else if (!line.trim().isEmpty()) {
                // Применяем кастомный перенос по словам
                String wrappedLine = wrapLongText(line, MAX_LINE_LENGTH);
                html.append("<p style='color: #E0E0E0; margin: 4px 0;'>").append(formatInline(wrappedLine)).append("</p>");
            } else {
                html.append("<br>");
            }
        }

        if (inTable) html.append("</table>\n");
        if (inCodeBlock) html.append("</pre>\n");

        return html.toString();
    }

    /**
     * Разбивает строку на строки не длиннее maxLength символов.
     * Перенос осуществляется строго по пробелам.
     */
    private static String wrapLongText(String text, int maxLength) {
        if (text == null || text.isEmpty() || text.length() <= maxLength) {
            return text;
        }

        StringBuilder sb = new StringBuilder();
        int currentLength = 0;
        // Разбиваем по пробелам, сохраняя сами пробелы
        String[] words = text.split("(?<= )");

        for (String word : words) {
            if (currentLength + word.length() > maxLength) {
                if (word.trim().isEmpty()) {
                    // Если слово состоит только из пробелов, переносим без добавления лишнего пробела
                    sb.append("<br>\n");
                    currentLength = 0;
                    continue;
                }
                sb.append("<br>\n");
                currentLength = word.length();
            } else {
                currentLength += word.length();
            }
            sb.append(word);
        }
        return sb.toString();
    }

    private static String formatInline(String line) {
        line = line.replaceAll("`([^`]+)`", "<code style='background-color: #1E1E1E; padding: 2px 4px; font-family: monospace; color: #A5D6FF;'>$1</code>");
        line = line.replaceAll("\\*\\*(.*?)\\*\\*", "<b style='color: #FFFFFF;'>$1</b>");
        line = line.replaceAll("\\*(.*?)\\*", "<i>$1</i>");
        return line;
    }
}