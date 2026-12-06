import '../../core/http/app_http_client.dart';
import '../../domain/models/company.dart';
import '../../domain/models/feed_item.dart';
import '../../domain/models/feed_source.dart';
import '../../domain/repositories/feed_repository.dart';
import '../../domain/services/deduplicator.dart';
import '../sources/google_news_source.dart';
import '../sources/sec_edgar_feed_source.dart';
import '../sources/yahoo_finance_source.dart';

/// Aggregates live RSS/Atom feeds across Google News, Yahoo Finance, and SEC EDGAR.
class FeedRepositoryImpl implements FeedRepository {
  FeedRepositoryImpl({
    required this._googleNews,
    required this._yahooFinance,
    required this._secEdgar,
  });

  factory FeedRepositoryImpl.fromHttpClient(AppHttpClient httpClient) {
    return FeedRepositoryImpl(
      googleNews: GoogleNewsSource(httpClient),
      yahooFinance: YahooFinanceSource(httpClient),
      secEdgar: SecEdgarFeedSource(httpClient),
    );
  }

  final GoogleNewsSource _googleNews;
  final YahooFinanceSource _yahooFinance;
  final SecEdgarFeedSource _secEdgar;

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

  Future<List<FeedItem>> _fetchSource(FeedSource source, Company company) {
    switch (source) {
      case FeedSource.googleNews:
        return _googleNews.fetch(company);
      case FeedSource.yahooFinance:
        return _yahooFinance.fetch(company);
      case FeedSource.secEdgar:
        return _secEdgar.fetch(company);
    }
  }
}
