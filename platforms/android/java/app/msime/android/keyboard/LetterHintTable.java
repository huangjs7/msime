package app.msime.android;

import java.util.Map;

/** 26 键字母键右上角的符号提示沿用百度布局：q1…p0 / a~ s@ d# f! g% h& j* k( l) / z（反引号） x/ c= v_ b: n; m?。中文标点生效时，Engine 有映射的标点键面与上屏内容同步（{@link #face}），下滑或长按交给 Engine 的标点路由（{@link #routesThroughEngine}）。 */
public final class LetterHintTable {
    private static final Map<String, String> HINTS = Map.ofEntries(
        Map.entry("q", "1"), Map.entry("w", "2"), Map.entry("e", "3"), Map.entry("r", "4"),
        Map.entry("t", "5"), Map.entry("y", "6"), Map.entry("u", "7"), Map.entry("i", "8"),
        Map.entry("o", "9"), Map.entry("p", "0"),
        Map.entry("a", "~"), Map.entry("s", "@"), Map.entry("d", "#"), Map.entry("f", "!"),
        Map.entry("g", "%"), Map.entry("h", "&"), Map.entry("j", "*"), Map.entry("k", "("),
        Map.entry("l", ")"),
        Map.entry("z", "`"), Map.entry("x", "/"), Map.entry("c", "="), Map.entry("v", "_"),
        Map.entry("b", ":"), Map.entry("n", ";"), Map.entry("m", "?"));

    private LetterHintTable() { }

    /**
     * 一个非英文模式字母键的提示字符。
     *
     * @param letter 小写或大写的单个 ASCII 字母
     * @return 提示字符；不是 26 个字母之一时返回 null
     */
    public static String hint(String letter) {
        if (letter == null || letter.length() != 1) return null;
        char c = TextPolicy.lowercase(letter).charAt(0);
        return HINTS.get(String.valueOf(c));
    }

    /** 百度 26 键的提示字符在中英文模式下相同；标点输出由 {@link #face} 单独处理。 */
    public static String hint(String letter, boolean english) {
        return hint(letter);
    }

    /**
     * 字母键右上角画的键面，也是下滑或长按时气泡显示的字符。
     *
     * @param letter 小写或大写的单个 ASCII 字母
     * @param chinesePunctuation 中文标点是否生效（{@code MSIMEInputService.sendsChinesePunctuation()}）
     * @return 中文标点生效时，Engine 有映射的标点按 {@link ChineseSymbolFaces} 转成中文键面；没有提示时返回 null
     */
    public static String face(String letter, boolean chinesePunctuation) {
        return face(letter, chinesePunctuation, ChineseSymbolFaces.Marks.DEFAULT);
    }

    /** 同 {@link #face(String, boolean)}，按引号样式画 " 的提示：直角引号下是『。 */
    public static String face(String letter, boolean chinesePunctuation, ChineseSymbolFaces.Marks marks) {
        return face(letter, false, chinesePunctuation, marks);
    }

    /** 按语言模式取角标，再独立应用中文标点键面；英文模式不转写中文标点。 */
    public static String face(String letter, boolean english, boolean chinesePunctuation,
            ChineseSymbolFaces.Marks marks) {
        return face(letter, english, false, chinesePunctuation, marks);
    }

    /** 日语方案的角标键面走日文表，画什么 Engine 就上屏什么；其余方案按中文标点开关转写。 */
    public static String face(String letter, boolean english, boolean japanese, boolean chinesePunctuation,
            ChineseSymbolFaces.Marks marks) {
        String hint = hint(letter, english);
        if (hint == null || english) return hint;
        if (japanese) return ChineseSymbolFaces.japaneseFace(hint);
        if (!chinesePunctuation) return hint;
        return ChineseSymbolFaces.face(hint, true, marks);
    }

    /**
     * 中文标点生效时，这个提示字符是否交给 Engine 的标点路由上屏，而不是按字面上屏。引擎会转写的映射包括 ( ) ? ! : ; 反斜线和下划线；其他提示按字面上屏。
     *
     * @param hint {@link #hint} 的结果
     */
    public static boolean routesThroughEngine(String hint) {
        return routesThroughEngine(hint, false);
    }

    /** 日语方案下这个提示是否交给 Engine 标点路由上屏：日文表里有映射的 ASCII 标点才走。 */
    public static boolean routesThroughEngine(String hint, boolean japanese) {
        if (hint == null || hint.length() != 1 || hint.charAt(0) >= 128) return false;
        return japanese
            ? !ChineseSymbolFaces.japaneseFace(hint).equals(hint)
            : !ChineseSymbolFaces.face(hint, true).equals(hint);
    }

    /** 某个字母键是否带提示。 */
    public static boolean hasHint(String letter) {
        return hint(letter) != null;
    }
}
