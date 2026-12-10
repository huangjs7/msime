package app.msime.android.dictionary;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 解析百度手机拼音的 UTF-16 词库导出。 */
public final class BaiduMobileDictionaryParser {
    public static final int MAX_BATCH_ENTRIES = 1000;

    private BaiduMobileDictionaryParser() {}

    public record Entry(String word, String pinyin, String sourceRank) {}

    public record Parsed(List<Entry> entries, int skippedRows) {
        public Parsed {
            entries = List.copyOf(entries);
        }

        /** 百度数值字段语义未确认，因此不把它导入为水杉词频。 */
        public String tsv(int start, int end) {
            if (start < 0 || end < start || end > entries.size()) throw new IndexOutOfBoundsException();
            StringBuilder result = new StringBuilder();
            for (int index = start; index < end; index++) {
                Entry entry = entries.get(index);
                result.append(entry.word()).append('\t').append(entry.pinyin()).append('\n');
            }
            return result.toString();
        }
    }

    /** 解析 {@code 词语(拼音音节|拼音音节) 排序值}；竖线分隔音节，数值仅保留作格式核对。 */
    public static Parsed parse(byte[] bytes) {
        String text = decode(bytes);
        if (text.startsWith("\ufeff")) text = text.substring(1);
        List<Entry> entries = new ArrayList<>();
        int skipped = 0;
        int start = 0;
        while (start < text.length()) {
            int end = start;
            while (end < text.length() && text.charAt(end) != '\r' && text.charAt(end) != '\n') end++;
            String line = text.substring(start, end).trim();
            start = end;
            if (start < text.length() && text.charAt(start) == '\r') start++;
            if (start < text.length() && text.charAt(start) == '\n') start++;
            if (line.isEmpty()) continue;

            int open = line.indexOf('(');
            int close = open < 1 ? -1 : line.indexOf(')', open + 1);
            if (close <= open + 1 || close == line.length() - 1) {
                skipped++;
                continue;
            }
            String word = line.substring(0, open);
            String pinyinList = line.substring(open + 1, close);
            String score = line.substring(close + 1).trim();
            if (!validWord(word) || !validScore(score) || line.indexOf('(', open + 1) >= 0
                    || line.indexOf(')', close + 1) >= 0) {
                skipped++;
                continue;
            }

            String[] syllables = pinyinList.split("\\|", -1);
            boolean valid = syllables.length > 0;
            for (String syllable : syllables) valid &= validSyllable(syllable);
            if (!valid) {
                skipped++;
                continue;
            }
            StringBuilder pinyin = new StringBuilder();
            for (String syllable : syllables) {
                if (pinyin.length() > 0) pinyin.append('\'');
                pinyin.append(syllable.toLowerCase(Locale.ROOT));
            }
            entries.add(new Entry(word, pinyin.toString(), score));
        }
        return new Parsed(entries, skipped);
    }

    private static String decode(byte[] bytes) {
        if (bytes == null || bytes.length < 2) throw new IllegalArgumentException("invalid Baidu dictionary file");
        int offset = 0;
        boolean littleEndian = true;
        if ((bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xfe) offset = 2;
        else if ((bytes[0] & 0xff) == 0xfe && (bytes[1] & 0xff) == 0xff) {
            offset = 2;
            littleEndian = false;
        }
        if (((bytes.length - offset) & 1) != 0) throw new IllegalArgumentException("invalid Baidu dictionary file");

        CharsetDecoder decoder = (littleEndian ? StandardCharsets.UTF_16LE : StandardCharsets.UTF_16BE)
            .newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset)).toString();
        } catch (CharacterCodingException error) {
            throw new IllegalArgumentException("invalid Baidu dictionary file", error);
        }
    }

    private static boolean validWord(String word) {
        if (word.isEmpty() || word.indexOf(')') >= 0) return false;
        for (int index = 0; index < word.length(); index++) {
            char value = word.charAt(index);
            if (Character.isWhitespace(value) || Character.isISOControl(value)) return false;
        }
        return true;
    }

    private static boolean validSyllable(String value) {
        if (value.isEmpty()) return false;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (!((character >= 'a' && character <= 'z') || (character >= 'A' && character <= 'Z'))) return false;
        }
        return true;
    }

    private static boolean validScore(String value) {
        if (value.isEmpty()) return false;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character < '0' || character > '9') return false;
        }
        return true;
    }
}
