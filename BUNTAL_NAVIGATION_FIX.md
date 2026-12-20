# Buntal TV 33.01 — Navigation Fix

Overlay for the original Buntal TV 33.01 Build Kit repository. Extract into the repository root and overwrite the two Java files. No changes to content policy, player, thumbnail loader, signing, dependencies or workflow.

Root cause: Leanback BrowseSupportFragment uses mCanShowHeaders to gate PageRow creation; HEADERS_DISABLED disables the PageRow factory and falls back to generic RowsSupportFragment. The external-navigation opt-in restores PageRow creation without displaying headers. Null title adapter guard is required because Buntal supplies its own title bar. Section callback checks the actual selected page and same-index refresh waits for the proper fragment.

This is a source repair, not an APK. Android compilation and runtime remain unverified.
