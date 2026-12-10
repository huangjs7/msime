package app.msime.android;

import app.msime.android.dictionary.BaiduCustomPhraseImporter;
import java.nio.charset.StandardCharsets;

public final class BaiduCustomPhraseImporterSmoke {
    private BaiduCustomPhraseImporterSmoke() {}

    public static void main(String[] args) {
        String source = "[custom]\nWX=0,测试短语\nabc=9,Keep  Spaces\nbad-code=1,跳过\nempty=1,\nwithtab=1,不要\t错列\ninvalid-position=10,跳过\n";
        byte[] littleEndian = source.getBytes(StandardCharsets.UTF_16LE);
        byte[] withBom = new byte[littleEndian.length + 2];
        withBom[0] = (byte) 0xff;
        withBom[1] = (byte) 0xfe;
        System.arraycopy(littleEndian, 0, withBom, 2, littleEndian.length);

        BaiduCustomPhraseImporter.Parsed parsed = BaiduCustomPhraseImporter.parse(withBom);
        check(parsed.entries().size() == 2, "valid rows should be retained");
        check(parsed.skippedRows() == 4, "malformed rows should be counted");
        check(parsed.tsv().equals("测试短语\twx\nKeep  Spaces\tabc\n"), "fields should be converted without changing phrase text");

        BaiduCustomPhraseImporter.Parsed withoutBom = BaiduCustomPhraseImporter.parse(littleEndian);
        check(withoutBom.entries().size() == 2, "UTF-16LE without a BOM should decode");
        byte[] crlf = source.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_16LE);
        check(BaiduCustomPhraseImporter.parse(crlf).entries().size() == 2, "CRLF rows should decode");
        byte[] bigEndian = source.getBytes(StandardCharsets.UTF_16BE);
        byte[] bigEndianWithBom = new byte[bigEndian.length + 2];
        bigEndianWithBom[0] = (byte) 0xfe;
        bigEndianWithBom[1] = (byte) 0xff;
        System.arraycopy(bigEndian, 0, bigEndianWithBom, 2, bigEndian.length);
        check(BaiduCustomPhraseImporter.parse(bigEndianWithBom).entries().size() == 2,
            "UTF-16BE with a BOM should decode");
        System.out.println("Baidu custom phrase import: passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
