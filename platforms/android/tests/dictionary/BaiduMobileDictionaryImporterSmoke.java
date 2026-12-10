package app.msime.android.dictionary;

import app.msime.android.DictionaryCollectionsStore;
import java.util.List;
import java.util.Set;

public final class BaiduMobileDictionaryImporterSmoke {
    static void check(boolean condition) { if (!condition) throw new AssertionError(); }

    public static void main(String[] args) {
        var old = new DictionaryCollectionsStore.Collection(
            "old", "百度手机词库", "pinyin", "import", "", "standard", true, 1, 0);
        var created = new DictionaryCollectionsStore.Collection(
            "new", "百度手机词库", "pinyin", "import", "", "standard", true, 1000, 0);
        var view = new DictionaryCollectionsStore.View(List.of(old, created), List.of("txt"), 0, null);
        check(BaiduMobileDictionaryImporter.newImportId(view, Set.of("old"), "百度手机词库").equals("new"));
        check(BaiduMobileDictionaryImporter.newImportId(view, Set.of("old", "new"), "百度手机词库") == null);
        check(BaiduMobileDictionaryImporter.newImportId(view, Set.of("old"), "其他词库") == null);

        var partial = new BaiduMobileDictionaryImporter.Outcome(
            1000, 3, 1, 1, false, "", "导入失败", true);
        String message = partial.message("百度手机词库");
        check(message.contains("已部分导入"));
        check(message.contains("后续批次失败：导入失败"));
        check(message.contains("未迁移为词频"));
    }
}
