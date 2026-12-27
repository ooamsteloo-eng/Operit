# CI #5 localization lint audit (2026-12-27)

CI run 52146786394 at 6e8f62a assembled and signed the debug APK, and
completed the full unit-test task. Lint remains red: 8,773 errors,
4,964 warnings and 118 hints, down exactly six errors from CI #4.
The StringFormatMatches category is absent from the CI #5 diagnostic
summary; the three typed AutoGLM placeholders are verified fixed.

A local source-level comparison of the actual CI #4 XML diagnostic
locations against the original v1.12.2 commit dbf71916fae9750cfdc9f9a774f5a0fee56633fb
used exact line matching (including displaced lines). Of 1,015
LocalContextGetResourceValueCall errors, 1,000 are on identical original
lines. Fifteen are newly added localization calls: one directly in
composition and fourteen in callbacks, launchers, coroutine/effect code
or async handlers. The direct call in ExternalHttpChatSettingsScreen
now uses stringResource so its example text responds to locale changes.
The other fourteen resolve messages on callback execution, where
composable APIs cannot be called directly; preserve that behavior.
This is a source-level comparison, not a same-toolchain upstream lint run.
No lint rules were disabled.

Other source-level error locations checked (MissingPermission,
MissingClass, NewApi, WrongConstant, ExperimentalAnnotationRetention,
ProtectedPermissions, UnspecifiedRegisterReceiverFlag, RestrictedApi,
LocalContextConfigurationRead, UnusedBoxWithConstraintsScope,
StringFormatInvalid and JavascriptInterface) are on exact unchanged
original lines. MissingTranslation remains 7,734, with no Russian
missing entries (179 new keys trigger missing translations for unrelated
locales). ExtraTranslation was reported for an original Japanese key.

The existing, individually tested phone APK is not replaced. An updated
debug artifact has a separate signing context: do not force reinstall
or remove user data. Full-project lint remains open and should not
be presented as passing.
