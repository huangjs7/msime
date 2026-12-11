package app.msime.android.test;

import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.json.JSONArray;
import org.json.JSONObject;

/** 只用合成拼写，确认点按组字光标后仍可直接插入、删除，不打开额外编辑界面。 */
final class CompositionMagnifierChecks {
    private CompositionMagnifierChecks() { }

    static void run(DeviceSmoke s) throws Exception {
        File root = s.getTargetContext().getFilesDir();
        JSONObject options = new JSONObject(new String(Files.readAllBytes(
            new File(root, "runtime-options.json").toPath()), StandardCharsets.UTF_8));
        File preferences = new File(options.getString("preferences_directory"), "preferences.json");
        byte[] original = preferences.exists() ? Files.readAllBytes(preferences.toPath()) : null;
        long revision = original == null ? 0 : new JSONObject(new String(original,
            StandardCharsets.UTF_8)).getLong("revision");
        try {
            JSONObject base = new JSONObject(options.getJSONObject("preferences").toString())
                .put("scheme", "quanpin").put("traditional_chinese_output", false)
                .put("touch_keyboard_layout", "twenty_six_key")
                .put("touch_spelling_editor", false)
                .put("learning", false).put("cloud_candidates", false)
                .put("mixed_input", new JSONObject().put("english", false).put("minimum_prefix", 2)
                    .put("emoji", false).put("kaomoji", false))
                .put("touch_keyboard_schemes", new JSONObject()
                    .put("enabled", new JSONArray().put("quanpin")).put("selected", "quanpin"));
            s.publish(preferences, new JSONObject().put("format_version", 1)
                .put("revision", ++revision).put("preferences", base).toString()
                .getBytes(StandardCharsets.UTF_8));
            s.restartIme();
            s.shellDiscard("am start -W -f 0x10008000 -n app.msime.android.test/.EditorActivity");
            s.tap(s.field("msime-test-plain"));
            if (DeviceSmoke.equalsText("英", s.await(s.key("中").or(s.key("英"))).getText()))
                s.tap(s.key("英"));

            s.stage = "26-key composition accepts spelling";
            for (String key : new String[] {"n", "i", "h", "a", "o"}) s.tap(s.key(key));
            s.await(s.describedPrefix("候选 1："));
            if (panelVisible(s)) throw new AssertionError("Typing opened the spelling editor");
            Rect keyboardBefore = settledImeBounds(s);

            s.stage = "tapping composition moves caret without opening editor UI";
            AccessibilityNodeInfo editor = s.await(s.field("msime-test-plain"));
            select(editor, 1);
            s.await(s.field("msime-test-plain").and(node -> node.getTextSelectionStart() == 1
                && node.getTextSelectionEnd() == 1));
            s.await(s.describedPrefix("候选 1："));
            SystemClock.sleep(250);
            if (panelVisible(s)) throw new AssertionError("Tapping composition opened the spelling editor");
            if (!keyboardBefore.equals(settledImeBounds(s)))
                throw new AssertionError("Moving the composition caret changed keyboard bounds");

            s.stage = "typing at tapped caret preserves remaining composition";
            s.tap(s.key("h"));
            s.await(s.field("msime-test-plain").and(node -> DeviceSmoke.equalsText("nhi'hao", node.getText())));
            s.stage = "backspace at tapped caret preserves remaining composition";
            s.tap(s.key("⌫"));
            s.await(s.field("msime-test-plain").and(node -> DeviceSmoke.equalsText("ni'hao", node.getText())));
            if (panelVisible(s)) throw new AssertionError("Composition editing opened extra UI");
        } finally {
            s.shellDiscard("am start -W -n app.msime.android/app.msime.android.home.HomeActivity");
            if (original == null) Files.deleteIfExists(preferences.toPath());
            else s.publish(preferences, original);
        }
    }

    private static boolean panelVisible(DeviceSmoke s) {
        s.dropStaleNodes();
        for (var window : s.automation.getWindows())
            if (s.find(window.getRoot(), s.described("拼写编辑面板")) != null) return true;
        return false;
    }

    private static Rect settledImeBounds(DeviceSmoke s) {
        Rect previous = null;
        int stable = 0;
        long deadline = SystemClock.uptimeMillis() + 5000;
        while (SystemClock.uptimeMillis() < deadline) {
            Rect current = imeBounds(s);
            if (current != null && current.equals(previous)) stable++;
            else {
                previous = current;
                stable = current == null ? 0 : 1;
            }
            if (stable >= 4) return new Rect(previous);
            SystemClock.sleep(100);
        }
        throw new AssertionError("Input method window bounds did not settle");
    }

    private static Rect imeBounds(DeviceSmoke s) {
        for (AccessibilityWindowInfo window : s.automation.getWindows()) {
            if (window.getType() != AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
            Rect bounds = new Rect();
            window.getBoundsInScreen(bounds);
            return bounds;
        }
        return null;
    }

    private static void select(AccessibilityNodeInfo node, int position) {
        Bundle selection = new Bundle();
        selection.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, position);
        selection.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, position);
        if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selection))
            throw new AssertionError("Synthetic editor rejected composition caret placement");
    }
}
