// Generateur PDF minimal sans dependance externe du module M7.
//
// Le backend n'embarque pas de bibliotheque PDF (OpenPDF indisponible au build).
// Cette classe produit un PDF 1.4 valide, en texte simple, avec les polices
// Type1 Helvetica et Helvetica-Bold, une pagination automatique et l'encodage
// Windows-1252 pour conserver les accents francais.
package com.ong.se.evaluation.application;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class SimplePdfWriter {
    private static final float PAGE_WIDTH = 595f;
    private static final float PAGE_HEIGHT = 842f;
    private static final float MARGIN = 50f;
    private static final float TOP = PAGE_HEIGHT - MARGIN;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private final List<Line> lines = new ArrayList<>();

    void title(String text) {
        add(text, true, 18f);
        add("", false, 8f);
    }

    void heading(String text) {
        add("", false, 6f);
        add(text, true, 13f);
    }

    void paragraph(String text) {
        add(text, false, 10f);
    }

    void line(String text) {
        add(text, false, 9.5f);
    }

    void blank() {
        add("", false, 9f);
    }

    private void add(String text, boolean bold, float size) {
        if (text == null || text.isEmpty()) {
            lines.add(new Line("", bold, size));
            return;
        }
        int maxChars = Math.max(24, (int) ((PAGE_WIDTH - 2 * MARGIN) / (size * 0.52f)));
        String normalized = text.replace("\r", "");
        for (String rawLine : normalized.split("\n", -1)) {
            wrap(rawLine, maxChars).forEach(wrapped -> lines.add(new Line(wrapped, bold, size)));
        }
    }

    private static List<String> wrap(String text, int maxChars) {
        List<String> result = new ArrayList<>();
        if (text.isBlank()) {
            result.add("");
            return result;
        }
        StringBuilder current = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (current.isEmpty()) {
                current.append(word);
            } else if (current.length() + 1 + word.length() <= maxChars) {
                current.append(' ').append(word);
            } else {
                result.add(current.toString());
                current.setLength(0);
                if (word.length() > maxChars) {
                    int start = 0;
                    while (start + maxChars < word.length()) {
                        result.add(word.substring(start, start + maxChars));
                        start += maxChars;
                    }
                    current.append(word.substring(start));
                } else {
                    current.append(word);
                }
            }
        }
        if (!current.isEmpty()) {
            result.add(current.toString());
        }
        return result;
    }

    byte[] build() {
        List<List<Line>> pages = paginate();
        int pageCount = pages.size();
        List<byte[]> objects = new ArrayList<>();
        // 1 : catalogue
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        // 2 : arbre des pages
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) {
            if (i > 0) {
                kids.append(' ');
            }
            kids.append(5 + 2 * i).append(" 0 R");
        }
        objects.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + pageCount + " >>"));
        // 3 et 4 : polices
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        // 5.. : pages et flux de contenu
        for (int i = 0; i < pageCount; i++) {
            int contentObject = 6 + 2 * i;
            String page = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + fmt(PAGE_WIDTH) + " " + fmt(PAGE_HEIGHT)
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentObject + " 0 R >>";
            objects.add(ascii(page));
            byte[] content = renderContent(pages.get(i));
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            write(stream, "<< /Length " + content.length + " >>\nstream\n");
            stream.writeBytes(content);
            write(stream, "\nendstream");
            objects.add(stream.toByteArray());
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, "%PDF-1.4\n");
        write(out, "%\u00e2\u00e3\u00cf\u00d3\n");
        int[] offsets = new int[objects.size() + 1];
        for (int i = 0; i < objects.size(); i++) {
            offsets[i + 1] = out.size();
            write(out, (i + 1) + " 0 obj\n");
            out.writeBytes(objects.get(i));
            write(out, "\nendobj\n");
        }
        int xrefOffset = out.size();
        write(out, "xref\n0 " + (objects.size() + 1) + "\n");
        write(out, "0000000000 65535 f \n");
        for (int i = 1; i <= objects.size(); i++) {
            write(out, String.format(Locale.ROOT, "%010d 00000 n \n", offsets[i]));
        }
        write(out, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefOffset
                + "\n%%EOF\n");
        return out.toByteArray();
    }

    private List<List<Line>> paginate() {
        List<List<Line>> pages = new ArrayList<>();
        List<Line> currentPage = new ArrayList<>();
        float used = 0f;
        float available = TOP - MARGIN;
        for (Line line : lines) {
            float leading = line.size() + 4f;
            if (!currentPage.isEmpty() && used + leading > available) {
                pages.add(currentPage);
                currentPage = new ArrayList<>();
                used = 0f;
            }
            currentPage.add(line);
            used += leading;
        }
        if (!currentPage.isEmpty() || pages.isEmpty()) {
            pages.add(currentPage);
        }
        return pages;
    }

    private byte[] renderContent(List<Line> pageLines) {
        StringBuilder content = new StringBuilder();
        content.append("BT\n");
        content.append(fmt(MARGIN)).append(' ').append(fmt(TOP)).append(" Td\n");
        for (Line line : pageLines) {
            content.append(line.bold ? "/F2 " : "/F1 ").append(fmt(line.size)).append(" Tf\n");
            content.append(fmt(line.size + 4f)).append(" TL\n");
            content.append('(').append(escape(line.text)).append(") Tj\nT*\n");
        }
        content.append("ET\n");
        return content.toString().getBytes(WIN_ANSI);
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> escaped.append("\\\\");
                case '(' -> escaped.append("\\(");
                case ')' -> escaped.append("\\)");
                case '\r' -> {
                }
                case '\n' -> escaped.append(' ');
                default -> escaped.append(c);
            }
        }
        return escaped.toString();
    }

    private static String fmt(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static byte[] ascii(String value) {
        return value.getBytes(WIN_ANSI);
    }

    private static void write(ByteArrayOutputStream out, String value) {
        out.writeBytes(ascii(value));
    }

    private record Line(String text, boolean bold, float size) {
    }
}
