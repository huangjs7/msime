package app.msime.android.candidate;

import android.util.AtomicFile;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Pinyin edition's small, editable, app-private Chinese-to-English glossary. */
public final class TechnicalGlossaryStore {
    private static final int MAX_BYTES = 1024 * 1024;
    private static final String DEFAULTS = ""
        + "# 每行一条：中文 = English；仅本机保存\n"
        + "考研英语 = English for China's postgraduate entrance exam\n"
        + "研究生入学考试 = postgraduate entrance examination\n"
        + "微电子 = microelectronics\n"
        + "半导体 = semiconductor\n"
        + "半导体器件 = semiconductor device\n"
        + "半导体器件物理 = physics of semiconductor devices\n"
        + "PN结 = p-n junction\n"
        + "掺杂 = doping\n"
        + "载流子 = charge carrier\n"
        + "电子 = electron\n"
        + "空穴 = hole\n"
        + "二极管 = diode\n"
        + "场效应晶体管 = field-effect transistor\n"
        + "金属氧化物半导体场效应晶体管 = metal-oxide-semiconductor field-effect transistor\n"
        + "阈值电压 = threshold voltage\n"
        + "栅极 = gate\n"
        + "源极 = source\n"
        + "漏极 = drain\n"
        + "数字电路 = digital circuits\n"
        + "模拟电路 = analog circuits\n"
        + "运算放大器 = operational amplifier\n"
        + "反馈 = feedback\n"
        + "逻辑门 = logic gate\n"
        + "组合逻辑 = combinational logic\n"
        + "时序逻辑 = sequential logic\n"
        + "触发器 = flip-flop\n"
        + "真值表 = truth table\n";

    private TechnicalGlossaryStore() {}

    /** Installed once for a new Pinyin profile; later settings edits are never overwritten. */
    public static void installDefaults(File stateRoot) throws IOException {
        File file = file(stateRoot);
        if (!file.exists()) writeStored(file, fromEditor(DEFAULTS));
    }

    /** A tab-free editor view that can be edited with an ordinary 26-key keyboard. */
    public static String loadForEditing(File stateRoot) throws IOException {
        File file = file(stateRoot);
        if (!file.isFile()) return formatForEditor(DEFAULTS);
        if (file.length() > MAX_BYTES) throw new IOException("本地释义文件超过 1 MiB");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (FileInputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (bytes.size() + count > MAX_BYTES) throw new IOException("本地释义文件超过 1 MiB");
                bytes.write(buffer, 0, count);
            }
        }
        return formatForEditor(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
    }

    public static void save(File stateRoot, String edited) throws IOException {
        writeStored(file(stateRoot), fromEditor(edited));
    }

    private static File file(File stateRoot) {
        return new File(stateRoot, "custom_translations.txt");
    }

    private static void writeStored(File file, String text) throws IOException {
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory())
            throw new IOException("无法创建本机释义目录");
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        AtomicFile destination = new AtomicFile(file);
        FileOutputStream output = null;
        try {
            output = destination.startWrite();
            output.write(bytes);
            destination.finishWrite(output);
        } catch (IOException error) {
            if (output != null) destination.failWrite(output);
            throw error;
        }
    }

    private static String formatForEditor(String stored) {
        StringBuilder edited = new StringBuilder(stored.length());
        for (String line : stored.split("\\R", -1)) {
            String trimmed = line.trim();
            int tab = line.indexOf('\t');
            if (!trimmed.isEmpty() && !trimmed.startsWith("#") && tab >= 0)
                edited.append(line, 0, tab).append(" = ").append(line.substring(tab + 1));
            else edited.append(line);
            edited.append('\n');
        }
        return edited.toString();
    }

    private static String fromEditor(String edited) throws IOException {
        if (edited == null) throw new IOException("本地释义内容为空");
        StringBuilder stored = new StringBuilder();
        for (String line : edited.split("\\R", -1)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                stored.append(line).append('\n');
                continue;
            }
            int separator = line.indexOf('\t');
            if (separator < 0) separator = line.indexOf('=');
            if (separator <= 0 || separator == line.length() - 1)
                throw new IOException("每个词条请写成：中文 = English");
            String source = line.substring(0, separator).trim();
            String gloss = line.substring(separator + 1).trim();
            if (source.isEmpty() || gloss.isEmpty() || hasControl(source) || hasControl(gloss)
                    || source.getBytes(StandardCharsets.UTF_8).length > 4096
                    || gloss.getBytes(StandardCharsets.UTF_8).length > 4096)
                throw new IOException("词条或释义为空、过长或含有控制字符");
            stored.append(source).append('\t').append(gloss).append('\n');
        }
        String result = stored.toString();
        if (result.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES)
            throw new IOException("本地释义文件超过 1 MiB");
        return result;
    }

    private static boolean hasControl(String value) {
        for (int index = 0; index < value.length(); index++) {
            if (Character.isISOControl(value.charAt(index))) return true;
        }
        return false;
    }
}
