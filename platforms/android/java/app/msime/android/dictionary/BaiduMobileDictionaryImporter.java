package app.msime.android.dictionary;

import android.content.Context;
import app.msime.android.DictionaryCollectionsStore;
import app.msime.android.NumberPolicy;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/** 按单次 1,000 条的限制导入百度手机拼音词库。 */
public final class BaiduMobileDictionaryImporter {
    private BaiduMobileDictionaryImporter() {}

    public record Outcome(int imported, int duplicates, int failed, int skippedRows, boolean truncated,
                          String applicationNotice, String failure, boolean partial) {
        public String message(String name) {
            if (!failure.isEmpty() && !partial) {
                return skippedRows == 0 ? failure : failure + "，跳过 " + NumberPolicy.groupedCount(skippedRows);
            }
            StringBuilder message = new StringBuilder(partial ? "已部分导入「" : "已导入「").append(name).append("」，")
                .append(NumberPolicy.groupedCount(imported));
            if (duplicates > 0) message.append("，跳过重复 ").append(NumberPolicy.groupedCount(duplicates));
            int unrecognized = failed + skippedRows;
            if (unrecognized > 0) message.append("，").append(NumberPolicy.grouped(unrecognized)).append(" 行无法识别");
            if (truncated) message.append("，词库已满");
            if (!applicationNotice.isEmpty()) message.append("；").append(applicationNotice);
            message.append("；百度数值字段含义未确认，未迁移为词频");
            if (!failure.isEmpty()) message.append("；后续批次失败：").append(failure);
            return message.toString();
        }
    }

    public static Outcome importFile(Context context, String id, String name, byte[] bytes) {
        BaiduMobileDictionaryParser.Parsed parsed;
        try {
            parsed = BaiduMobileDictionaryParser.parse(bytes);
        } catch (IllegalArgumentException error) {
            return failed("无法解码文件，请选择百度手机词库导出的 ch3.txt。");
        }
        if (parsed.entries().isEmpty()) {
            return new Outcome(0, 0, 0, parsed.skippedRows(), false, "",
                "没有可转换的百度手机词库词条。", false);
        }

        Set<String> existingIds = new HashSet<>();
        if (id == null) {
            DictionaryCollectionsStore.Result<DictionaryCollectionsStore.View> before =
                DictionaryCollectionsStore.load(context);
            if (!before.ok()) return failed(before.failure());
            for (DictionaryCollectionsStore.Collection collection : before.value().collections()) {
                existingIds.add(collection.id());
            }
        }

        int imported = 0;
        int duplicates = 0;
        int failed = 0;
        boolean truncated = false;
        boolean completedBatch = false;
        String applicationNotice = "";
        String targetId = id;
        for (int start = 0; start < parsed.entries().size(); start += BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES) {
            int end = Math.min(start + BaiduMobileDictionaryParser.MAX_BATCH_ENTRIES, parsed.entries().size());
            byte[] batch = parsed.tsv(start, end).getBytes(StandardCharsets.UTF_8);
            DictionaryCollectionsStore.Result<DictionaryCollectionsStore.View> result =
                DictionaryCollectionsStore.importFile(context, "txt", targetId, name, batch, "pinyin");
            if (!result.ok()) {
                return new Outcome(imported, duplicates, failed, parsed.skippedRows(), truncated,
                    applicationNotice, result.failure(), completedBatch);
            }
            completedBatch = true;
            if (targetId == null) {
                targetId = newImportId(result.value(), existingIds, name);
                if (targetId == null) {
                    return new Outcome(imported, duplicates, failed, parsed.skippedRows(), truncated,
                        applicationNotice, "无法继续定位新建的词库分组", true);
                }
            }
            DictionaryCollectionsStore.ImportReport report = result.value().importReport();
            if (report == null) imported += end - start;
            else {
                imported += report.imported();
                duplicates += report.duplicates();
                failed += report.failed();
                truncated |= report.truncated();
                if (applicationNotice.isEmpty()) applicationNotice = report.applicationNotice();
            }
            if (truncated) break;
        }
        return new Outcome(imported, duplicates, failed, parsed.skippedRows(), truncated,
            applicationNotice, "", false);
    }

    private static String newImportId(DictionaryCollectionsStore.View view, Set<String> existingIds, String name) {
        String found = null;
        for (DictionaryCollectionsStore.Collection collection : view.collections()) {
            if (existingIds.contains(collection.id()) || !collection.name().equals(name)
                    || !"pinyin".equals(collection.kind()) || !"import".equals(collection.sourceType())
                    || !collection.acceptsImport("txt")) continue;
            if (found != null) return null;
            found = collection.id();
        }
        return found;
    }

    private static Outcome failed(String failure) {
        return new Outcome(0, 0, 0, 0, false, "", failure, false);
    }
}
