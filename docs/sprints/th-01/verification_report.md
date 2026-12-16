# TH-01 Verification Report — First Manifestation

- **Sprint:** TH-01 — First Manifestation
- **Date of Verification:** 2026-12-16
- **Verified By:** Junior Developer / Team Hub Engineering
- **Status:** VERIFIED & COMPLETE

---

## 1. Toolchain & Environment Baseline

| Component | Pinned Version / Detail |
|---|---|
| **JDK** | Eclipse Temurin OpenJDK 21.0.12.1 LTS |
| **Kotlin** | `2.1.0` |
| **Compose Multiplatform** | `1.7.3` |
| **Android Gradle Plugin** | `8.7.3` |
| **Android SDK** | API 35 (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`) |
| **SQLDelight** | `2.0.2` |
| **Gradle** | `8.11.1` |

---

## 2. Automated Test Results

- **Command:** `.\gradlew.bat :composeApp:desktopTest --console=plain`
- **Total Tests Executed:** 31
- **Failures / Errors:** 0 (100% Passed)

### Test Coverage Matrix
1. **Domain Layer (13 tests):**
   - `TeamIdTest`: Value retention, blank validation rejection.
   - `TeamNameTest`: Valid preservation, whitespace trimming, whitespace-only rejection, empty rejection.
   - `TeamDescriptionTest`: Valid preservation, nullable normalization, whitespace-only normalization.
2. **Application Layer (9 tests):**
   - `CreateTeamUseCaseTest`: Valid persistence, internal ID & timestamp assignment, blank name rejection, whitespace normalization, optional description handling, persistence failure translation.
   - `GetCurrentTeamUseCaseTest`: Team retrieval, empty state detection, read failure reporting.
3. **Persistence Adapter Layer (5 tests):**
   - `SqlDelightTeamRepositoryTest`: Empty database check, full record insertion and retrieval, nullable description handling, real file close-and-reopen restart simulation, schema error translation.
4. **Presentation Layer (4 tests):**
   - `TeamHubViewModelTest`: Initial launch transitions to Welcome, team existence transitions to Workspace, blank name validation feedback, successful submission transitions to Workspace.

---

## 3. Platform Verification Artifacts

### 3.1 Windows Desktop Target
- **Live Launch Verification:** Verified with team `Aryntra` (`An smart ecosystem`).
- **Team ID:** Generated UUID format `team-4bbc90bc-8034-4230-9019-e7ffa659e1e5`.
- **Local Database Location:** `%LOCALAPPDATA%\TeamHub\teamhub.db`
- **Restart Verification:** Process terminated and relaunched; restored team data directly into the active workspace without data loss.

### 3.2 Android Target
- **Build Target:** `:composeApp:assembleDebug`
- **APK Output Location:** `composeApp/build/outputs/apk/debug/composeApp-debug.apk`
- **Installation Command:**
  ```powershell
  adb install -r composeApp/build/outputs/apk/debug/composeApp-debug.apk
  ```