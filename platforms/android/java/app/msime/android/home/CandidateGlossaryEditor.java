package app.msime.android.home;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import app.msime.android.candidate.TechnicalGlossaryStore;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.io.IOException;

/** Small editor for the Pinyin edition's app-private offline glossary. */
final class CandidateGlossaryEditor {
    private CandidateGlossaryEditor() {}

    static void show(Context context) {
        File stateRoot = new File(context.getFilesDir(), "bootstrap/state");
        EditText editor = new EditText(context);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setMinLines(12);
        editor.setMaxLines(18);
        editor.setVerticalScrollBarEnabled(true);
        int padding = Math.round(16 * context.getResources().getDisplayMetrics().density);
        editor.setPadding(padding, padding, padding, padding);
        try {
            editor.setText(TechnicalGlossaryStore.loadForEditing(stateRoot));
        } catch (IOException error) {
            Toast.makeText(context, "读取本机离线释义失败", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
            .setTitle("本机离线术语")
            .setMessage("每行一条，格式为“中文 = English”。只保存在本机；开启“离线释义”后，候选显示英文但选中后仍只输入中文。")
            .setView(editor)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(button -> {
                try {
                    TechnicalGlossaryStore.save(stateRoot, editor.getText().toString());
                    Toast.makeText(context, "已保存到本机", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                } catch (IOException error) {
                    editor.setError(error.getMessage());
                }
            }));
        dialog.show();
    }
}
