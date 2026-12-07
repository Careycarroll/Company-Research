import '../../core/http/app_http_client.dart';
import '../../domain/models/company.dart';
import '../../domain/models/feed_item.dart';
import '../../domain/models/feed_source.dart';
import '../../domain/models/financial_snapshot.dart';
import '../../domain/repositories/feed_repository.dart';
import '../../domain/services/deduplicator.dart';
import '../sources/economist_source.dart';
import '../sources/google_news_source.dart';
import '../sources/press_releases_source.dart';
import '../sources/sec_edgar_feed_source.dart';
import '../sources/sec_financial_snapshot_source.dart';
import '../sources/seeking_alpha_source.dart';
import '../sources/yahoo_finance_source.dart';

/// Aggregates live RSS/Atom feeds and on-demand SEC EDGAR data.
class FeedRepositoryImpl implements FeedRepository {
  FeedRepositoryImpl({
    required this._googleNews,
    required this._yahooFinance,
    required this._pressReleases,
    required this._seekingAlpha,
    required this._economist,
    required this._secEdgar,
    required this._secFinancialSnapshot,
  });

  factory FeedRepositoryImpl.fromHttpClient(AppHttpClient httpClient) {
    return FeedRepositoryImpl(
      googleNews: GoogleNewsSource(httpClient),
      yahooFinance: YahooFinanceSource(httpClient),
      pressReleases: PressReleasesSource(httpClient),
      seekingAlpha: SeekingAlphaSource(httpClient),
      economist: EconomistSource(httpClient),
      secEdgar: SecEdgarFeedSource(httpClient),
      secFinancialSnapshot: SecFinancialSnapshotSource(httpClient),
    );
  }

  final GoogleNewsSource _googleNews;
  final YahooFinanceSource _yahooFinance;
  final PressReleasesSource _pressReleases;
  final SeekingAlphaSource _seekingAlpha;
  final EconomistSource _economist;
  final SecEdgarFeedSource _secEdgar;
  final SecFinancialSnapshotSource _secFinancialSnapshot;

  @override
  Future<FeedFetchResult> fetchCompanyFeed(
    Company company, {
    Set<FeedSource>? sources,
  }) async {
    final activeSources = sources ?? FeedSource.values.toSet();
    final items = <FeedItem>[];
    final errors = <FeedSource, String>{};

    await Future.wait(
      activeSources.map((source) async {
        try {
          final fetched = await _fetchSource(source, company);
          items.addAll(fetched);
        } on HttpFetchException catch (e) {
          errors[source] = e.message;
        } catch (e) {
          errors[source] = e.toString();
        }
      }),
    );

    final deduplicated = FeedDeduplicator.deduplicate(items);
    return FeedFetchResult(
      items: deduplicated,
      sourceErrors: Map.unmodifiable(errors),
    );
  }

  @override
  Future<FinancialSnapshot> fetchFinancialSnapshot(Company company) {
    return _secFinancialSnapshot.fetch(company);
  }

  Future<List<FeedItem>> _fetchSource(FeedSource source, Company company) {
    switch (source) {
      case FeedSource.googleNews:
        return _googleNews.fetch(company);
      case FeedSource.yahooFinance:
        return _yahooFinance.fetch(company);
      case FeedSource.pressReleases:
        return _pressReleases.fetch(company);
      case FeedSource.seekingAlpha:
        return _seekingAlpha.fetch(company);
      case FeedSource.economist:
        return _economist.fetchCompany(company);
      case FeedSource.secEdgar:
        return _secEdgar.fetch(company);
    }
  }
}
