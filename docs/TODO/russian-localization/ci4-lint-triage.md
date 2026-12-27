# CI #4 lint triage (2026-12-27)

Build 52140221818 on 8e225c0 assembled and signed the debug APK and completed
the unit-test task (six existing skipped tests). The full lint task failed
with 8,779 errors and 4,964 warnings. Verified encrypted XML artifact digest
and decrypted the actual report locally; no report or APK published publicly.

* 7,734 MissingTranslation errors: **zero mention Russian**. Other locale
  coverage: Japanese 7,619, Korean/Portuguese/Indonesian 420 each,
  Malay/Romanian/Spanish 340 each, English 6 (overlapping counts). 179
  MissingTranslation errors relate to the added localized resource files,
  because the fork provides Chinese/default, English and Russian for new
  keys, not seven unrelated languages. Preserve other languages and normal
  Android fallback; do not disable lint or fabricate other translations.
* 1,015 LocalContextGetResourceValueCall, including 255 in paths changed
  by this fork; a changed path is not proof of a new diagnostic. A
  same-toolchain original v1.12.2 lint comparison is still needed.
* Six StringFormatMatches errors concern three added AutoGLM log resource
  keys: integer maxSteps/displayId and Boolean useVirtualScreen. Use d/d/b
  respectively in all three supplied locales; check exact placeholder
  parity and AAPT2 compiled resources. No runtime output wording changed.
* Two StringFormatInvalid errors and one ExtraTranslation occur in original
  resources/calls; don't assume unrelated issues have been fixed.
* The first MissingPermission diagnostic points to an upstream unchanged
  Bluetooth file. That is not evidence that every error is upstream.

The working phone version already passed the user's Astra OAuth and Shizuku
test. Do not force reinstall a different debug signing certificate. The
current patch improves future builds without touching that phone installation.
