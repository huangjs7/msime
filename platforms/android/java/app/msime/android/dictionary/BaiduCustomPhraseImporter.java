package app.msime.android.dictionary;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Decodes Baidu's local UTF-16 custom-phrase export into the existing QuickPhrase TSV format. */
public final class BaiduCustomPhraseImporter {
    private BaiduCustomPhraseImporter() {}

    public record Entry(String key, String phrase) {}

    public record Parsed(List<Entry> entries, int skippedRows) {
        public Parsed {
            entries = List.copyOf(entries);
        }

        /** QuickPhrase's standard import is phrase-first; omitted weights use its neutral default. */
        public String tsv() {
            StringBuilder result = new StringBuilder();
            for (Entry entry : entries) result.append(entry.phrase()).append('\t').append(entry.key()).append('\n');
            return result.toString();
        }
    }

    /**
     * Parse records shaped as {@code shortcut=position,phrase}. The Baidu candidate position is
     * validated but not copied as a QuickPhrase weight; the target importer supplies its default.
     */
    public static Parsed parse(byte[] bytes) {
        String text = decode(bytes);
        if (text.startsWith("\ufeff")) text = text.substring(1);
        List<Entry> entries = new ArrayList<>();
        int skipped = 0;
        int start = 0;
        while (start < text.length()) {
            int end = start;
            while (end < text.length() && text.charAt(end) != '\r' && text.charAt(end) != '\n') end++;
            String line = text.substring(start, end);
            start = end;
            if (start < text.length() && text.charAt(start) == '\r') start++;
            if (start < text.length() && text.charAt(start) == '\n') start++;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")
                    || (trimmed.startsWith("[") && trimmed.endsWith("]"))) continue;

            int equals = line.indexOf('=');
            int comma = equals < 0 ? -1 : line.indexOf(',', equals + 1);
            if (equals <= 0 || comma <= equals + 1 || comma == line.length() - 1) {
                skipped++;
                continue;
            }
            String key = line.substring(0, equals).trim();
            String position = line.substring(equals + 1, comma).trim();
            String phrase = line.substring(comma + 1);
            if (!validKey(key) || !validPosition(position) || !validPhrase(phrase)) {
                skipped++;
                continue;
            }
            entries.add(new Entry(key.toLowerCase(Locale.ROOT), phrase));
        }
        return new Parsed(entries, skipped);
    }

    private static String decode(byte[] bytes) {
        if (bytes == null || bytes.length < 2) throw new IllegalArgumentException("invalid Baidu phrase file");
        int offset = 0;
        boolean littleEndian = true;
        if ((bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xfe) offset = 2;
        else if ((bytes[0] & 0xff) == 0xfe && (bytes[1] & 0xff) == 0xff) {
            offset = 2;
            littleEndian = false;
        }
        if (((bytes.length - offset) & 1) != 0) throw new IllegalArgumentException("invalid Baidu phrase file");

        CharsetDecoder decoder = (littleEndian ? StandardCharsets.UTF_16LE : StandardCharsets.UTF_16BE)
            .newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset)).toString();
        } catch (CharacterCodingException error) {
            throw new IllegalArgumentException("invalid Baidu phrase file", error);
        }
    }

    private static boolean validKey(String key) {
        if (key.isEmpty() || key.length() > 32) return false;
        for (int index = 0; index < key.length(); index++) {
            char value = key.charAt(index);
            if (!((value >= 'a' && value <= 'z') || (value >= 'A' && value <= 'Z'))) return false;
        }
        return true;
    }

    private static boolean validPosition(String value) {
        return value.length() == 1 && value.charAt(0) >= '0' && value.charAt(0) <= '9';
    }

    private static boolean validPhrase(String phrase) {
        if (phrase.trim().isEmpty()) return false;
        for (int index = 0; index < phrase.length(); index++) {
            if (Character.isISOControl(phrase.charAt(index))) return false;
        }
        return true;
    }
}
