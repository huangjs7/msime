package app.msime.android.dictionary;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class BaiduMobileDictionaryParserSmoke {
    static void check(boolean condition) { if (!condition) throw new AssertionError(); }

    public static void main(String[] args) {
        byte[] body = "合成词(he|cheng|ci) 12345\r\n无效记录 20\n另一词(ling|wai|ci) 99\n"
            .getBytes(StandardCharsets.UTF_16LE);
        byte[] bytes = new byte[body.length + 2];
        bytes[0] = (byte) 0xff;
        bytes[1] = (byte) 0xfe;
        System.arraycopy(body, 0, bytes, 2, body.length);

        BaiduMobileDictionaryParser.Parsed parsed = BaiduMobileDictionaryParser.parse(bytes);
        check(parsed.entries().size() == 2);
        check(parsed.skippedRows() == 1);
        check(parsed.entries().get(0).word().equals("合成词"));
        check(parsed.entries().get(0).pinyin().equals("he'cheng'ci"));
        check(parsed.entries().get(0).sourceRank().equals("12345"));
        check(parsed.tsv(0, 1).equals("合成词\the'cheng'ci\n"));
        check(parsed.tsv(1, 2).equals("另一词\tling'wai'ci\n"));
        check(BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES == 1000);

        StringBuilder largeFile = new StringBuilder();
        for (int index = 0; index < BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES + 1; index++) {
            largeFile.append("合成词(jia|yi|ci) 10000\n");
        }
        byte[] largeBody = largeFile.toString().getBytes(StandardCharsets.UTF_16LE);
        byte[] largeBytes = new byte[largeBody.length + 2];
        largeBytes[0] = (byte) 0xff;
        largeBytes[1] = (byte) 0xfe;
        System.arraycopy(largeBody, 0, largeBytes, 2, largeBody.length);
        BaiduMobileDictionaryParser.Parsed large = BaiduMobileDictionaryParser.parse(largeBytes);
        check(large.entries().size() == BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES + 1);
        check(large.tsv(0, BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES).lines().count()
            == BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES);
        check(large.tsv(BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES, large.entries().size())
            .lines().count() == 1);

        byte[] malformed = Arrays.copyOf(bytes, bytes.length - 1);
        boolean rejected = false;
        try {
            BaiduMobileDictionaryParser.parse(malformed);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected);
    }
}
