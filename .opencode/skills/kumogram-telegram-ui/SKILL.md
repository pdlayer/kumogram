---
name: KumoGram Telegram UI
description: Use for KumoGram Android screens, settings, navigation, rows, theming, localization, and visual review against the DrKLO Telegram UI.
---

# KumoGram UI: follow the host app

Use Android Views and Telegram's existing UI infrastructure for KumoGram settings. Material 3 Expressive is a visual reference, not permission to change the UI stack, introduce a second palette, or invent features. Follow the user's reference for hierarchy and placement, not for their current theme, links, categories, or branding.

## Implementation recipe

1. **Entry.** In `SettingsActivity.fillItems`, insert a `SettingCell.Factory.of(...)` item immediately before the Account row, with a unique constant ID, the KumoGram glyph and the localized entry title. Use the existing icon size and tint treatment. Dispatch that ID to `presentSettingFragment(new KumoSettingsActivity())` in the click switch. `ProfileActivity` is not the main settings screen.
2. **Screen shell.** `KumoSettingsActivity` extends `UniversalFragment`. Return `true` from `useSimpleActionBar()` and `isSupportEdgeToEdge()`. In `createView`, call `setHasOwnBackground(true)` before `super.createView(context)`, then enable `listView.setSections()` and `listView.setSectionsDrawBackground(true)`. Return `listView` from `getListViewForSimpleGlass()` so the shared header can respond to scroll. Use its existing Back action; do not add a second toolbar or launch a separate Android Activity.
3. **Branded header.** Add one non-clickable custom `UItem.UItemFactory` row, first in `fillItems`, outside the rounded settings group. Use a vertical `LinearLayout` with centered children and wrap-content height: approved vector logo, app name, then version. Starting dimensions in dp: 24 top padding, 72 logo, 12 logo-to-name, 4 name-to-version, 24 bottom padding. Use 22sp medium for the name and 14sp regular for the version. Load the logo from a drawable, not a letter in a circle; don't substitute a Telegram logo. Hide a decorative logo from accessibility when the app name is next to it. Never use `asHeader`/`asShadow` for these three elements.
4. **Content.** Append only approved settings or links, grouped by purpose. Use `UItem.asHeader` for actual section labels and `SettingCell.Factory` for icon/title/subtitle rows. Put `UItem.asShadow(null)` between groups when a section boundary is needed. Keep a group contiguous instead of drawing a card around each row. For rows without approved content or destinations, omit the rows and their section headings; don't add no-op tiles. Keep text and icon positioning start/end aware.
5. **Colors.** Let the fragment/list draw surfaces. For custom Views use `ThemeBind.textColor(view, key, resourcesProvider)`: `key_windowBackgroundWhiteBlackText` for the name, `key_windowBackgroundWhiteGrayText` for version and secondary text, and `key_windowBackgroundWhiteBlueText` only for intentionally accented text. Resolve other fills or tints with `Theme.getColor(key, resourcesProvider)` and bind custom drawables to theme changes. Never feed a hardcoded light/dark flag or wallpaper palette to this screen.
6. **Strings.** For strings read through `LocaleController`, add the same resource key to the upstream `values/strings.xml` and `values-ru/strings.xml` so the generator sees it. A standalone `kumo_strings.xml` is not interchangeable with this path. If using Android resources instead, read with `Context.getString` under the app locale and confirm the locale survives APK language filtering. Test the actual installed label and title in both languages.

## Do / don't

- Use the existing fragment stack, shared back affordance, insets, and glass header when the matching upstream screen uses them. Reuse section and row components, including their existing paddings and ripple.
- Match the reference's **layout hierarchy**, not merely its colors. The requested branded header is meaningful content (logo/name/version), not a list section title. `UItem.asHeader("KumoGram")` creates an accent section label and `asShadow(version)` creates a footer; they are not a substitute for a designed header. Implement a dedicated View only where no existing equivalent fits. Use approved branding and real content; no placeholder monogram, fake links or invented settings.
- Keep the active Telegram theme. Never use Material dynamic color from wallpaper, a fixed black background, or an independent Compose theme for this screen. Don't claim UI parity just because a native container is used.
- Check the string pipeline, not just `values-ru/`. `TelegramBuildAppPlugin.kt` only includes named `strings.xml` files in its input, and the app uses `localeFilters` with `zz`. Custom resource files may compile but produce `LOC_ERR:null` through `LocaleController.getString(int)`, or quietly fall back to English in the APK. Use the actual generated locale pipeline or explicitly verify packaged translations for a separate local-resource path.

## Acceptance

- Build `./gradlew :TMessagesProj_App:assembleAfatDebug`. A successful build is not a visual check.
- On a device/emulator, open the main settings, confirm the row is above Account, tap it, check back navigation, and compare screenshots with adjacent Telegram settings in the same session/theme.
- Check both light and dark, at least one custom theme when available, and Russian and English. Verify title, hierarchy, spacing, icon alignment, text contrast, scrolling and system bars; reject `LOC_ERR`, unintended language fallback and blank filler. Redact personal information in screenshots used for documentation.
- If no device is available, say exactly which checks were not run. Never claim visual or runtime verification from Gradle output.
