# TH-03.5 Post-Sprint Engineering Report
## Brand Identity Integration & UI Refinement

**Milestone:** TH-03.5 | **Baseline:** `v-TH-0.3` (`031e1bf`) | **Release:** `v-TH-0.3.5`
**Branch:** `feat/th-03.5-brand-ui-refinement` → merged to `main` (no-ff)
**Platforms:** Windows Desktop (JVM), Android | **Verification:** 486 test executions, 0 failures

---

## 1. Executive Summary

TH-03.5 was a **presentation-layer-only** milestone with a hard constraint: give Team Hub a real visual identity and a professional application shell without touching domain logic, application use cases, persistence adapters, or the database schema. That constraint held to zero exceptions. The product now ships with:

- A codified brand palette and equal-priority Light/Dark Material3 themes
- The custom logo wired into the desktop window chrome, in-app brand surfaces, and the Android launcher icon set
- A unified application shell: contextual top bar, contextual navigation panel, shell host
- A keyboard-first, navigation-only Command Palette (`Ctrl+K`)
- Contextual floating interactions (project popover menus)
- Visual density and hierarchy passes across all four primary screens
- 7 new unit tests covering palette filtering and destination resolution

## 2. What Was Implemented, and How

### 2.1 Brand Foundation — `presentation/theme/`

**Color system.** Single source of truth in `Color.kt`: a `TeamHubColors` object holding every brand token — Deep Navy `#0B192C`, Electric Blue `#1E3E62`, Burnt Orange `#FF6500`, Off-White `#F5F7FA` — plus derived container and error tokens. `Theme.kt` builds two complete Material3 `ColorScheme`s (`LightColorScheme`, `DarkColorScheme`) from those tokens, and `TeamHubTheme` selects between them via `isSystemInDarkTheme()`. No third-party theming libraries. All composables consume color exclusively through `MaterialTheme.colorScheme` — never through hardcoded literals at call sites. That discipline matters and is discussed again in §3.1.

**Brand composables** (`Brand.kt`):
- `TeamHubEmblem` — parametric, vector-drawn abstract geometric emblem (Canvas + `DrawScope.drawPath`, dual interlocking polygons). Scales and recolors to any context.
- `TeamHubLogo` — renders the official asset from Compose Multiplatform resources with rounded clip geometry and border framing.
- `TeamHubBrandHeader` — logo/emblem + wordmark + milestone badge, reused across welcome and onboarding surfaces.

### 2.2 Logo Asset Integration (explicit requirement)

The supplied asset arrived as `TH_logo.jpeg`. The Compose resource compiler mandates lowercase resource names, so it was normalized to `th_logo.jpeg` under `commonMain/composeResources/drawable/`.

- **Desktop:** `desktopMain/resources/icon.png` attached via `Window(icon = painterResource("icon.png"))` in `Main.kt`.
- **Android:** The manifest previously declared **no icon at all** — the app would have shipped with the platform default placeholder. We generated the full legacy mipmap matrix (`mipmap-mdpi` → `mipmap-xxxhdpi`, 48–192px) in both `ic_launcher.png` and `ic_launcher_round.png` variants from the desktop `icon.png` master, using a PowerShell + `System.Drawing` script (high-quality bicubic resampling; round variant produced via elliptical clip path), then wired `android:icon` / `android:roundIcon` in `AndroidManifest.xml`. APK reassembled and verified (9.68 MB debug artifact).

**Honest limitation:** these are legacy PNG mipmaps, not API 26+ adaptive icons (`mipmap-anydpi-v26` foreground/background layers). They render correctly across launchers but won't participate in adaptive masking/motion effects. Also, the master art is ~33 KB — if higher-resolution source art exists, regenerating will produce crisper xxxhdpi output. Both flagged as follow-ups.

### 2.3 Application Shell — `presentation/shell/`

Three new components:
- **`ContextualTopBar.kt`** — workspace title, active team identity, search trigger with visible `Ctrl+K` hint, quick actions (create project, switch team).
- **`ContextualNavPanel.kt`** — responsive: rail/sidebar at desktop width, drawer behavior at compact width; active-route indication using Burnt Orange / Electric Blue.
- **`TeamHubShell.kt`** — the host wrapping the *existing* state-driven navigation (`TeamHubState`: Welcome / CreateTeam / TeamSelection / Workspace) and installing global keyboard handling via `onKeyEvent`.

This was deliberately a **wrapping exercise, not a rewrite**. Navigation state ownership stayed exactly where TH-01..TH-03 put it. The shell renders and dispatches; it does not own routes.

### 2.4 Command Palette (`Ctrl+K`)

`CommandPalette.kt` implements the palette per scope: `NavigationCommand` model + `CommandCategory` grouping + `CommandPaletteDialog` with case-insensitive query filtering (title and keyword matching), keyboard list navigation, and dispatch back into existing navigation transitions. **Navigation-only by design** — no business actions (create/archive) from the palette, keeping the milestone's risk profile clean and its blast radius limited to presentation.

Coverage: `CommandPaletteNavigationTest.kt` adds 7 unit tests — empty-query passthrough, case-insensitive title match, keyword match, no-match empty result, and destination resolution for workspace routes, project directory, and team switching.

### 2.5 Contextual Interactions & Screen Polish

`ContextualActions.kt` provides `ContextualProjectMenu` (edit / archive / details) wired strictly to existing use cases. Density and hierarchy passes on `WelcomeScreen`, `CreateTeamScreen`, `TeamSelectionScreen`, `TeamWorkspaceScreen`: brand-first centered welcome card, elevated team cards with search, cohesive project cards with active/archived segmentation, status badges, and popover menus. No new domains, no new routes, no new use cases.

## 3. Problems Encountered and How We Mitigated

Candid account, chronological:

**3.1 — Theme.kt compilation failure (missing import + scattered literals).**
The first theme pass inlined `Color(0xFF…)` literals directly in `Theme.kt` without importing `androidx.compose.ui.graphics.Color`, and duplicated container tokens inline. Build broke. The fix wasn't just the import — the new semantic container tokens (`LightElectricBlueContainer`, `LightErrorContainer`) were moved into `TeamHubColors` in `Color.kt`. A compile fix became a design-system improvement: every color literal now lives in exactly one place. Commit `fa1fd88`.

**3.2 — Brand.kt compilation failure (duplicate `@Composable`).**
A copy-paste slip stacked two `@Composable` annotations on `TeamHubLogo` ("This annotation is not repeatable"). Trivial fix (commit `e0e4146`), but it validated the working method: compile after every surgical edit, never batch.

**3.3 — Compose resource lowercase constraint.**
`TH_logo.jpeg` is rejected by the Compose resource compiler. Mitigation was dictated by the tooling: normalize to `th_logo.jpeg`. Future asset drops should be pre-normalized before they enter the tree.

**3.4 — Documentation convention violation (caught pre-commit).**
Reports were initially staged for `docs/milestones/th-03.5/` — but repo convention is `docs/sprints/<id>/` (s0, th-01 … th-03 all conform). Caught before anything was committed; moved to `docs/sprints/th-03.5/`. Zero history pollution.

**3.5 — Android had zero launcher-icon infrastructure.**
No `android:icon`, no `androidMain/res/` tree. Rather than hand-editing five density folders of PNGs, we generated the matrix programmatically — one deterministic, re-runnable script. This doubles as the asset pipeline for when higher-resolution source art arrives.

**3.6 — Operational tooling slips (PowerShell/git), zero code impact.**
`Select-String -Recurse` doesn't exist (corrected to `Get-ChildItem -Recurse | Select-String`); a `git add` was passed a variable holding file *text* instead of a path (corrected to explicit paths); CRLF warnings on commit are cosmetic Windows line-ending notices. None of these leaked into committed history as defects.

## 4. Compliance & Invariance

| Constraint | Result |
|---|---|
| No DB migrations / schema changes | SQLDelight diff vs `main`: **zero** — schema remains v3 (`0.sqm`, `1.sqm`, `2.sqm` untouched) |
| Hexagonal boundaries | No domain/application leakage into presentation; shell dispatches through existing use cases only |
| State-driven navigation | `TeamHubState` / `WorkspaceRoute` ownership unchanged |
| No third-party navigation libraries | None added; palette and shell are hand-rolled Compose |
| Light/Dark parity | Both schemes ship with full token coverage, verified across all polished screens |

## 5. Verification

- Full suite: **486 test executions across all Gradle test tasks/targets — 0 failures, 0 errors, 0 skipped**, including the 7 new palette tests.
- Desktop: `compileKotlinDesktop` clean.
- Android: `compileDebugKotlinAndroid` clean; `assembleDebug` → `composeApp-debug.apk` (9.68 MB).
- Manual smoke: shell, palette hotkey, contextual menus, both themes, welcome → selection → workspace flow.

## 6. Known Limitations & Recommended Follow-ups

1. **Adaptive icons (API 26+):** add `mipmap-anydpi-v26` XML with foreground/background layers; regenerate from higher-res master art if available.
2. **Palette scope:** extend with business actions once the use-case surface stabilizes post-TH-04.
3. **Android hotkey parity:** `Ctrl+K` is desktop-first; Android relies on the search affordance. Low priority.
4. **OLED true-black dark variant** and other deferred tokens are captured in `TH-03.5_UI_UX_DIRECTION_AND_DEFERRED_DESIGN.md`.
5. **Screenshot/golden tests** for shell and palette would harden future refactors; current coverage is logic-level only.

## Appendix — Commit History

```
1616de7 docs(th-03.5): implementation spec + UI/UX direction
668d81a docs(th-03.5): Stage 0 repository inspection
cddd929 feat(branding): palette + adaptive theme foundation
fa1fd88 fix(theme): Color import + centralized container tokens
91f1487 feat(brand): logo across window, theme, headers
e0e4146 fix(brand): remove duplicate @Composable
5f9cbc0 feat(presentation): shell — top bar, nav panel, host
943d8a8 feat(navigation): command palette (Ctrl+K) + contextual actions
54235de feat(presentation): workspace density + onboarding polish
575840e test(th-03.5): palette navigation unit tests
3f17dbb feat(android): launcher mipmaps + manifest icons
038487e docs(th-03.5): completion/verification reports
```

---

**One verification note before you circulate this:** the merge into `main` and the `v-TH-0.3.5` tag were issued in the final step, but I didn't see the command output confirmed in the transcript. Before distributing this report, run `git log --oneline main -n 3` and `git tag -l "v-TH-0.3.5"` to confirm both landed — and `git push origin main --tags` if the remote needs updating.