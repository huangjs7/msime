package app.msime.android.policy;

import app.msime.android.AppEdition;
import org.json.JSONException;
import org.json.JSONObject;

/** Android 快捷短语混输的版本默认值；显式用户选择始终优先。 */
public final class QuickPhrasePreferencePolicy {
    private QuickPhrasePreferencePolicy() {}

    /** 缺字段时使用当前版本默认值；显式设置始终优先。 */
    public static boolean enabled(JSONObject mixed) {
        return mixed != null && enabled(mixed.has("quick_phrase"), mixed.optBoolean("quick_phrase", false),
            AppEdition.current());
    }

    /** 供不依赖 Android JSON 运行时的冒烟测试核对版本默认值。 */
    public static boolean enabled(boolean present, boolean value, AppEdition edition) {
        return present ? value : defaultEnabled(edition);
    }

    public static boolean defaultEnabled(AppEdition edition) {
        return edition != null && "pinyin".equals(edition.id());
    }

    /** 把旧 Android 文档的缺字段补成当前版本默认值，避免运行时恢复共享层默认。 */
    public static void normalize(JSONObject preferences) throws JSONException {
        if (preferences == null) return;
        JSONObject mixed = preferences.optJSONObject("mixed_input");
        if (mixed != null && !mixed.has("quick_phrase")) mixed.put("quick_phrase", defaultEnabled(AppEdition.current()));
    }
}
