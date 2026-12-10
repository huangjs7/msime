# Android 26-Key and Baidu Phrase Import Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Provide a separate Android Pinyin edition with only 26-key full Pinyin and an offline importer for the phone's Baidu custom-phrase export.

**Architecture:** Filter Android scheme availability for the existing `pinyin` flavor. Decode Baidu's UTF-16 INI in a small Java parser, convert its shortcut and phrase fields into the existing QuickPhrase text-import path, and let client-services keep the data in a local quick-phrase collection.

**Tech Stack:** Android Java, existing Android IME host, existing Rust client-services dictionary importer, Gradle flavors.

**Spec:** `docs/superpowers/specs/2026-12-10-android26-baidu-phrases.md`

## Global Constraints

- Do not include personal phrase contents in source, tests, logs, or Git history.
- Do not interpret Baidu's numeric candidate position field as personal frequency.
- Keep the original Baidu app/data and Android default IME unchanged.
- Use offline local import; do not add an online dependency.

## Review Focus

- UTF-16LE files with or without a BOM must decode without corrupting phrase text.
- Malformed rows and unsupported delimiters must be counted, not silently changed.
- Phrase text containing TSV control characters must not shift columns.
- Baidu's per-entry candidate position must not be silently converted into MSIME frequency or slot behavior.
- Existing non-pinyin editions and the `full` edition must retain their available schemes.
- Old stored layout selections in the `pinyin` flavor must resolve to 26-key full Pinyin.

---

### Task 1: Baidu custom-phrase import

**Files:**
- Create: `platforms/android/java/app/msime/android/dictionary/BaiduCustomPhraseImporter.java`
- Modify: `platforms/android/java/app/msime/android/dictionary/DictionaryCollectionsStore.java`
- Modify: `platforms/android/java/app/msime/android/home/LexiconPage.java`
- Modify: `platforms/android/java/app/msime/android/policy/QuickPhrasePreferencePolicy.java`
- Modify: `platforms/android/java/app/msime/android/home/LexiconGroupDialogs.java` only if the existing target filter requires it
- Test: `platforms/android/tests/dictionary/BaiduCustomPhraseImporterSmoke.java`
- Test: `platforms/android/tests/dictionary/DictionaryCollectionsStoreSmoke.java`
- Test: `platforms/android/tests/home/QuickPhrasePreferencePolicySmoke.java`

**Interfaces:**
- Produces a sanitized TSV payload in QuickPhrase word-first order, a rejected-row count, and no raw source excerpts; the `pinyin` edition enables phrase candidates by default unless the user explicitly turns them off.
- The import request sends `kind=quickPhrase`; the existing generic importer still handles TSV validation and collection writes.

- [x] Add synthetic smoke cases for UTF-16LE with/without BOM, UTF-16BE with BOM, CRLF, `[section]` headers, `shortcut=position,phrase`, and rejected malformed rows; use only fabricated phrases.
- [ ] Run the focused Android host check and confirm the new cases fail before the parser/bridge exists.
- [x] Add the bounded decoder, field parser, and `baidu_cphrase` import route to a QuickPhrase collection.
- [ ] Run the focused Android host check; confirm valid entries and skipped counts.
- [x] Commit this task on the feature branch.

### Task 2: Limit the Pinyin flavor to 26-key full Pinyin

**Files:**
- Modify: `platforms/android/java/app/msime/android/core/AppEdition.java`
- Modify: `platforms/android/java/app/msime/android/keyboard/KeyboardScheme.java`
- Test: `platforms/android/tests/keyboard/KeyboardSchemeSmoke.java`
- Test: `platforms/android/tests/keyboard/TouchKeyStyleSmoke.java`
- Test: `platforms/android/tests/settings/ShuangpinPreeditSettingsSmoke.java`

**Interfaces:**
- The filter applies only to Android flavor id `pinyin`; `full` and other editions retain current behavior.

- [x] Add a synthetic scheme-resolution check for a `pinyin` edition with stale requests for 9-key and 18-key layouts.
- [ ] Run the focused Android host check and confirm the new check fails before the filter exists.
- [x] Limit `pinyin` edition scheme availability to `QUANPIN`, leaving English mode untouched.
- [ ] Suppress the scheme-selection onboarding step and Shuangpin-specific setting for this single-scheme edition.
- [ ] Run the focused Android host check and confirm the fallback and `full` edition behavior.
- [x] Commit this task on the feature branch.

### Task 3: Review and local verification

- [ ] Run the repository Android host check (unavailable here: Bash, JDK, and Android API 35 are missing).
- [x] `git diff --check` is clean.
- [x] Review the diff for private data and unintended changes; inspect the real phone export only through counts and redacted structure.
- [x] Do not install the APK or switch the phone's default IME in this phase.

### Next product phase: curated offline English terms

- Reuse the Engine's existing Chinese-to-English candidate-gloss path and user `custom_translations.txt` override; avoid adding a translation API dependency.
- Curate a small study list for graduate English and semiconductor/electronics, recording authoritative references for each technical translation.
- Add an Android workflow to add and edit local term glosses without replacing an existing personal sidecar.
- Verify a term such as 半导体 displays semiconductor as candidate information and selecting it inserts only 半导体.

### Usable-build comparison

- Build and install the separate `pinyin` flavor while leaving Baidu enabled and the system default unchanged.
- Compare matched common chat sentences and professional terms against Baidu: first-candidate correctness, taps per sentence, and response time.
- Record conditions and results; report measured gaps instead of claiming parity from feature coverage.
