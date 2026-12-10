package app.msime.android;

import app.msime.android.policy.QuickPhrasePreferencePolicy;

/** Android 快捷短语混输默认值与显式用户选择。 */
public final class QuickPhrasePreferencePolicySmoke {
    private QuickPhrasePreferencePolicySmoke() {}

    public static void main(String[] args) {
        AppEdition pinyin = AppEdition.of("pinyin", "quanpin,shuangpin", "quanpin", false);
        check(QuickPhrasePreferencePolicy.enabled(false, false, pinyin), "missing setting defaults on for Pinyin");
        check(!QuickPhrasePreferencePolicy.enabled(false, true, AppEdition.FULL), "full edition keeps its current default");
        check(QuickPhrasePreferencePolicy.enabled(true, true, AppEdition.FULL), "explicit enable remains authoritative");
        check(!QuickPhrasePreferencePolicy.enabled(true, false, pinyin), "explicit disable remains authoritative");
        System.out.println("quick phrase preference policy: passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

}
