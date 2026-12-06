# Company-Research — V1 Architecture

## 1. Goals & Scope (V1)
Deliver a fast, clean, cross-platform Flutter app (Android, macOS Desktop, GitHub Pages Web) that lets a user:
1. Search for any public company by **name** or **ticker symbol** (e.g., `"Apple"` or `"AAPL"`).
2. Automatically resolve **Ticker ↔ Company Name ↔ CIK** using SEC EDGAR `company_tickers.json` (with local cache / bundled fallback).
3. Fetch and parse live **RSS 2.0 & Atom** feeds in real time:
   - **Google News RSS** (company name / ticker query)
   - **Yahoo Finance RSS** (ticker-based headline feed)
   - **SEC EDGAR Atom** (recent `8-K`, `10-Q`, `10-K` filings via CIK)
4. **Deduplicate & Tag** feed items (URL canonicalization + normalized title similarity, plus rule-based tags like `SEC Filing`, `Earnings`, `Guidance`, `M&A`, `Analyst`, `News`).
5. View and filter the unified research feed in an **adaptive Material 3** UI, and open source articles in the system browser / external tab.

---

## 2. Layered Module Structure (`lib/`)

```text
lib/
├── main.dart                  # Entry point & dependency wiring
├── core/
│   ├── theme/                 # Material 3 light/dark ThemeData & color tokens
│   ├── http/                  # Platform-aware HttpClient (direct vs. Web CORS proxy)
│   ├── config/                # User-Agent, feed URLs, proxy settings
│   └── utils/                 # Date parsing (RFC 822 / ISO 8601), HTML entity/tag stripping
├── domain/                    # Pure Dart (NO flutter/material imports)
│   ├── models/
│   │   ├── company.dart       # Company(ticker, name, cik, exchange?)
│   │   ├── feed_source.dart   # Enum: googleNews, yahooFinance, secEdgar
│   │   ├── research_tag.dart  # Enum: secFiling, earnings, guidance, ma, analyst, news
│   │   └── feed_item.dart     # FeedItem(id, title, summary, url, publishedAt, source, tags)
│   ├── services/
│   │   ├── deduplicator.dart  # Canonical URL + title similarity deduplication
│   │   └── tagger.dart        # Deterministic keyword + source-based tagging
│   └── repositories/
│       ├── ticker_repository.dart
│       └── feed_repository.dart
├── data/
│   ├── parsers/
│   │   └── rss_atom_parser.dart      # Unified RSS 2.0 & Atom XML parser (package:xml)
│   ├── sources/
│   │   ├── sec_edgar_ticker_source.dart  # Fetches/caches company_tickers.json
│   │   ├── google_news_source.dart
│   │   ├── yahoo_finance_source.dart
│   │   └── sec_edgar_feed_source.dart
│   └── repositories/
│       ├── ticker_repository_impl.dart
│       └── feed_repository_impl.dart
├── state/
│   └── research_controller.dart   # ChangeNotifier managing search, resolution, feed, filters
└── ui/
    ├── screens/
    │   └── research_home_screen.dart  # Adaptive layout (mobile vs. desktop/web split or wide)
    └── widgets/
        ├── company_search_bar.dart    # Autocomplete search by ticker or name
        ├── company_header_card.dart   # Resolved ticker, name, CIK, refresh button
        ├── tag_filter_bar.dart        # FilterChips for source & research tags
        └── feed_item_card.dart        # Clean article/filing card with badges & timestamp
```

---

## 3. Key Technical Decisions

### 3.1 Ticker ↔ Company Name Resolution
- **Primary Source:** `https://www.sec.gov/files/company_tickers.json`
  - Format: map of `{ "0": { "cik_str": 320193, "ticker": "AAPL", "title": "Apple Inc." }, ... }`.
  - Requires a compliant SEC `User-Agent` header (e.g., `CompanyResearch/1.0 (contact@example.com)`).
- **Indexing & Matching:**
  - Build an in-memory index on load: exact ticker match first (case-insensitive), then ticker prefix, then company name substring/token match, ranked by relevance.
  - Cache the JSON locally (via `shared_preferences` or app cache directory on native) with a TTL (e.g., 7 days) + a small bundled JSON asset of top tickers for instant offline/Web startup.

### 3.2 Live RSS / Atom Parsing & Normalization
- Use `package:xml` (pure Dart, works identically on Android, macOS, and Web) to parse both:
  - **RSS 2.0** (`<rss><channel><item>`) — Google News & Yahoo Finance
  - **Atom** (`<feed><entry>`) — SEC EDGAR (`https://www.sec.gov/cgi-bin/browse-edgar?action=getcompany&CIK={cik10}&type=&dateb=&owner=include&count=40&output=atom`)
- Normalize dates across RFC 822 (`EEE, dd MMM yyyy HH:mm:ss zzz`) and ISO 8601 (`DateTime.parse`).
- Strip HTML tags/entities from `<description>` / `<summary>` snippets into clean plain-text previews.

### 3.3 Deduplication & Tagging
- **Deduplication (`Deduplicator`):**
  1. Canonicalize URLs (strip tracking query params like `utm_*`, `guccounter`, trailing slashes).
  2. Group/merge items with identical canonical URLs or high normalized-title overlap (e.g., Jaccard token similarity ≥ 0.80 within a 48-hour window), keeping the richest summary and merging source attribution if needed.
- **Tagging (`ResearchTagger`):**
  - Source-driven: SEC EDGAR items → `SEC Filing` (+ form type `8-K`, `10-Q`, `10-K` if present).
  - Keyword-driven on title + summary: `Earnings` (`earnings`, `EPS`, `quarter`, `Q1`–`Q4`, `revenue`), `Guidance` (`guidance`, `outlook`, `forecast`), `M&A` (`acquire`, `acquisition`, `merger`, `buyout`), `Analyst` (`upgrade`, `downgrade`, `price target`, `rating`), defaulting to `News`.

### 3.4 Web / GitHub Pages CORS Strategy
- On **Android** and **macOS Desktop**, `package:http` makes direct HTTPS requests with custom headers (`User-Agent` for SEC EDGAR).
- On **Web (`kIsWeb`)**, browsers block cross-origin requests to Google News, Yahoo Finance, and SEC EDGAR because those servers do not send permissive `Access-Control-Allow-Origin` headers.
- **V1 Approach:**
  - Abstract all HTTP fetches behind `AppHttpClient`.
  - On native (`!kIsWeb`), fetch directly.
  - On Web (`kIsWeb`), route requests through a configurable CORS proxy URL (configurable in Settings / build-time `--dart-define=CORS_PROXY_URL=...`, with a clear UI notice when no proxy is configured or when a browser CORS error occurs).

### 3.5 Adaptive Material 3 UI
- **Compact (< 600dp, Android phone):** Single-column layout with top search bar, collapsible company header, horizontal scrollable filter chips, and `ListView` of feed cards.
- **Medium / Expanded (≥ 600dp, macOS Desktop & Web):** Centered max-width content column (e.g., `960dp`) or two-pane master-detail (left: search + filters + feed list; right: selected article summary & metadata preview with "Open in Browser" action).

---

## 4. Planned V1 Milestones
1. **M1 — Foundation & Domain Models:** Dependencies (`http`, `xml`, `url_launcher`, `intl`, `shared_preferences`), `core/` utilities, `domain/` models, deduplicator, tagger, and unit tests.
2. **M2 — Ticker Resolution & Live Feeds:** SEC EDGAR `company_tickers.json` resolver, RSS/Atom parser, Google News / Yahoo Finance / SEC EDGAR sources, fixture-based tests.
3. **M3 — Adaptive Material 3 UI:** Search autocomplete, company header, tag/source filters, feed list & detail/launcher, dark/light theme.
4. **M4 — Platform Polish & GitHub Pages:** Android/macOS network permissions (`INTERNET`, macOS `com.apple.security.network.client` entitlement), Web CORS proxy support, and GitHub Actions workflow for GitHub Pages deployment.
