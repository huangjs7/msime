# Android 26-Key and Baidu Phrase Scope

## Goal

Build the initial Android product around 26-key full Pinyin and provide an offline path to import the user's Baidu custom phrases.

## Confirmed source data

- The phone's `cphrase.ini` is UTF-16LE and has 79 record-shaped lines.
- Records use `shortcut=position,phrase`; this phone's 79 rows use position values `0` or `9`.
- Baidu help describes `0` as first candidate and `9` as tenth. The current Android QuickPhrase importer has no per-entry slot field, so it will not map this to word frequency or claim to preserve candidate placement.
- The current file has 75 letter-only shortcuts, 4 shortcuts outside the target's supported alphabet, and two repeated shortcut groups. Imported duplicates remain separate rows.
- The candidate-position fields on the 75 supported rows are 65 `0` values and 10 `9` values. They are Baidu positions, not portable frequency values.
- The file remains on the phone. Personal phrase contents must not enter source, test fixtures, logs, or Git history.

## Product constraints

- Use the existing Android `pinyin` edition as the separate installable product, limited to 26-key full Pinyin. Keep its English mode.
- Import phrases into local quick-phrase storage, without a network service.
- In the `pinyin` edition, show imported quick phrases in ordinary Pinyin candidates by default; keep an explicit user setting authoritative.
- Keep Baidu installed and leave Android's current default IME unchanged.
- Report unconvertible rows; do not claim Baidu ranking or learning data was restored.

## Success criteria

- The `pinyin` edition exposes only the 26-key full-Pinyin scheme, including when stored preferences request another layout, and skips the single-scheme onboarding choice step.
- A UTF-16 Baidu phrase export imports to a local quick-phrase collection; malformed rows are counted.
- Quick phrases are available in ordinary Pinyin candidates by default in the `pinyin` edition.
- Synthetic checks contain no real user phrase data.
- The change passes the available Android host checks and has a clean `git diff --check`.
