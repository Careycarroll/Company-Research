import 'dart:async';

import '../../domain/models/company.dart';
import '../../domain/repositories/ticker_repository.dart';
import '../sources/bundled_tickers.dart';
import '../sources/sec_edgar_ticker_source.dart';

/// In-memory cached [TickerRepository] backed by SEC EDGAR and [bundledTickers].
class TickerRepositoryImpl implements TickerRepository {
  TickerRepositoryImpl(
    this._source, {
    this._fallbackTickers = bundledTickers,
    this._cacheTtl = const Duration(hours: 12),
    DateTime Function()? clock,
  }) : _clock = clock ?? DateTime.now;

  final SecEdgarTickerSource _source;
  final List<Company> _fallbackTickers;
  final Duration _cacheTtl;
  final DateTime Function() _clock;

  List<Company>? _cachedCompanies;
  DateTime? _loadedAt;
  Future<List<Company>>? _inFlightLoad;

  bool get isUsingFallback => _cachedCompanies == null;

  bool get _hasFreshCache {
    final cached = _cachedCompanies;
    final loadedAt = _loadedAt;
    return cached != null &&
        loadedAt != null &&
        _clock().difference(loadedAt) < _cacheTtl;
  }

  /// Triggers a non-blocking background refresh of the SEC ticker directory.
  void warmUp() {
    if (_hasFreshCache || _inFlightLoad != null) return;
    unawaited(_ensureLoaded());
  }

  Future<List<Company>> _ensureLoaded() async {
    if (_hasFreshCache) {
      return _cachedCompanies!;
    }

    if (_inFlightLoad != null) {
      return _inFlightLoad!;
    }

    final future = _loadRemoteWithFallback();
    _inFlightLoad = future;
    try {
      return await future;
    } finally {
      _inFlightLoad = null;
    }
  }

  Future<List<Company>> _loadRemoteWithFallback() async {
    try {
      final remote = await _source.fetchAll();
      if (remote.isNotEmpty) {
        _cachedCompanies = remote;
        _loadedAt = _clock();
        return remote;
      }
    } catch (_) {
      // Fall back to cached or bundled tickers when offline or CORS-blocked.
    }
    return _cachedCompanies ?? _fallbackTickers;
  }

  @override
  Future<List<Company>> search(String query, {int limit = 15}) async {
    final trimmed = query.trim();
    if (trimmed.isEmpty) return const [];

    // Kick off remote refresh in the background so typing stays instantaneous.
    warmUp();
    final companies = _cachedCompanies ?? _fallbackTickers;
    final upper = trimmed.toUpperCase();
    final lower = trimmed.toLowerCase();

    final scored = <({Company company, int score})>[];
    for (final company in companies) {
      final score = _matchScore(company, upper: upper, lower: lower);
      if (score > 0) {
        scored.add((company: company, score: score));
      }
    }

    scored.sort((a, b) {
      final byScore = b.score.compareTo(a.score);
      if (byScore != 0) return byScore;
      final byTickerLen = a.company.ticker.length.compareTo(
        b.company.ticker.length,
      );
      if (byTickerLen != 0) return byTickerLen;
      return a.company.ticker.compareTo(b.company.ticker);
    });

    return scored
        .take(limit)
        .map((entry) => entry.company)
        .toList(growable: false);
  }

  @override
  Future<Company?> resolveExact(String tickerOrName) async {
    final trimmed = tickerOrName.trim();
    if (trimmed.isEmpty) return null;

    final upper = trimmed.toUpperCase();
    final lower = trimmed.toLowerCase();

    // Check already-available companies first for instant resolution.
    final quickMatch = _findExact(
      _cachedCompanies ?? _fallbackTickers,
      upper: upper,
      lower: lower,
    );
    if (quickMatch != null) return quickMatch;

    // Otherwise await the full SEC directory for less-common tickers.
    final allCompanies = await _ensureLoaded();
    return _findExact(allCompanies, upper: upper, lower: lower);
  }

  static Company? _findExact(
    List<Company> companies, {
    required String upper,
    required String lower,
  }) {
    for (final company in companies) {
      if (company.ticker == upper) return company;
    }
    for (final company in companies) {
      if (company.name.toLowerCase() == lower) return company;
    }
    return null;
  }

  static int _matchScore(
    Company company, {
    required String upper,
    required String lower,
  }) {
    if (company.ticker == upper) return 100;
    if (company.ticker.startsWith(upper)) return 80;

    final lowerName = company.name.toLowerCase();
    if (lowerName == lower) return 75;
    if (lowerName.startsWith(lower)) return 60;
    if (lowerName.contains(lower)) return 40;
    if (company.ticker.contains(upper)) return 25;
    return 0;
  }
}
