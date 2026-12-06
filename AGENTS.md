# AGENTS.md — Company-Research

## Project Overview
**Company-Research** (`Careycarroll/Company-Research`) is a cross-platform **Flutter** application targeting **Android**, **macOS Desktop**, and **GitHub Pages Web**.

### Core Capabilities
- **Company & Ticker Resolution:** Search by company name or ticker symbol (e.g., `"Apple"` or `"AAPL"`) with automatic Ticker ↔ Company Name ↔ CIK resolution using SEC EDGAR `company_tickers.json` (plus bundled/cached fallback).
- **Live RSS / Atom Research Feed:** Fetch and parse live feeds in real time (Google News RSS, Yahoo Finance RSS, SEC EDGAR 8-K/10-Q/10-K Atom feeds), deduplicate overlapping articles, tag/categorize items (e.g., `SEC Filing`, `Earnings`, `M&A`, `News`), and present a clean Material 3 adaptive UI.
- **Web / CORS Awareness:** Android and macOS Desktop fetch feeds directly (note: SEC EDGAR requires a descriptive `User-Agent` header). Browser CORS blocks direct third-party RSS/SEC fetches on Web/GitHub Pages, so the HTTP layer must support a configurable CORS proxy / Web-safe fallback without breaking direct native fetches.

---

## Architecture & Directory Layout
Keep layers cleanly separated:
- `lib/core/` — App theme (Material 3), config/constants, platform-aware HTTP client abstraction (direct vs. CORS proxy on Web), and shared utilities.
- `lib/domain/` — Pure Dart models (`Company`, `FeedItem`, `FeedSource`, `ResearchTag`), repository interfaces, deduplication, and keyword/source tagging logic. **No `material_ui` / `flutter/material.dart` imports in `domain/`.**
- `lib/data/` — Concrete implementations: SEC EDGAR ticker resolver, RSS 2.0 / Atom XML parser, feed source adapters (Google News, Yahoo Finance, SEC EDGAR), and local cache.
- `lib/state/` — App/screen state controllers (`ChangeNotifier` / `ValueNotifier` or chosen state layer) coordinating search, resolution, and feed loading.
- `lib/ui/` — Adaptive Material 3 screens and widgets (responsive layout for Android phone, macOS desktop window, and Web).
- `test/` — Pure Dart unit tests (using offline XML/JSON fixtures—never live network calls) and widget tests.
- `docs/` — Architecture docs and ADRs.

---

## Coding & Quality Standards
- Follow `analysis_options.yaml` (`flutter_lints`). Keep `flutter analyze` warning-free.
- Prefer small, single-purpose files and pure functions for parsing, normalization, deduplication, and tagging.
- Never hardcode secrets or API keys.
- All network calls in tests must be mocked/stubbed with local fixtures.

---

## Local Environment
- **OS / Shell:** Apple Silicon macOS (`zsh`)
- **Flutter:** Installed via Homebrew (`/opt/homebrew/bin/flutter`)
- **Java:** OpenJDK 21 (`/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`)
- **Android SDK:** `android-35` (`/opt/homebrew/share/android-commandlinetools`)
- **Android Emulator:** AVD `GymClubPixel`
- **GitHub CLI:** `gh` authenticated as `Careycarroll`

---

## Agent Command Execution Policy (STRICT)
- **Do NOT** run `flutter test`, `flutter build`, `git commit`, `git push`, or `gh` commands automatically.
- At the end of each task, provide a **single copy/pasteable `&&`-chained command block** for the user to run in their terminal (including idempotent `gh` milestone/issue tracking when applicable).
