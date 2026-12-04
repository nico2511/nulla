# Nulla 0.2.88

## Changes

1. **Drawer status bar insets** — `EdgeToEdge.applyDrawerInsets` forwards insets from `DrawerLayout` to `drawerScroll`; `clipToPadding=true` on the drawer so the header does not draw under the status bar.
2. **Pro upsell UI removed** — drawer badges/banner, settings Pro card, backup/scheduled Pro FAB labels, paywall navigation on backup/scheduled/theme apply.

## Pro mentions removed from visible UI

| Location | Removed |
|----------|---------|
| `drawer_view.xml` | `plusBadge1`, `plusBadge2` (`title_qksms_plus` / Nulla Pro) |
| `drawer_view.xml` | `plusBanner` (`drawer_plus_banner_title`, `drawer_plus_banner_summary`) |
| `settings_controller.xml` | `nullaPro` card (`settings_pro_title`, price, summary, purchase/restore) |
| `SettingsController` | Theme summary no longer uses `settings_theme_summary_pro_required` |
| `backup_controller.xml` / `BackupController` | FAB label/icon no longer show `title_qksms_plus` when locked |
| `scheduled_activity.xml` | Upgrade FAB hidden; compose always available |
| `toolbar_reply_action.xml` / `ComposeActivity` | Reply lock CD no longer references Nulla Pro |
| `values` / `values-fr` `theme_pro_note` | Neutral copy without Pro upsell |
| `foss` `theme_pro_note` | No “Pro” wording |

Dead code paths (`PlusActivity`, `pro_recap_*` strings) remain for unused screens; no menu entry opens them after this change.

## Tests

- `MainDrawerStatusBarInset088Test.openDrawer_inboxStartsBelowStatusBarInset` — PASSED
- `Main088DrawerScreenshotTest.openDrawer_statusBarInset_1080x2400` — PASSED