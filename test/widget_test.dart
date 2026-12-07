import 'package:company_research/data/cache/cache_settings.dart';
import 'package:company_research/domain/models/company.dart';
import 'package:company_research/domain/models/feed_item.dart';
import 'package:company_research/domain/models/feed_source.dart';
import 'package:company_research/domain/models/financial_snapshot.dart';
import 'package:company_research/domain/models/research_tag.dart';
import 'package:company_research/domain/repositories/feed_repository.dart';
import 'package:company_research/domain/repositories/ticker_repository.dart';
import 'package:company_research/main.dart';
import 'package:company_research/state/research_controller.dart';
import 'package:flutter_test/flutter_test.dart';

class _StubTickerRepository implements TickerRepository {
  @override
  Future<Company?> resolveExact(String tickerOrName) async => null;

  @override
  Future<List<Company>> search(String query, {int limit = 15}) async =>
      const [];
}

class _StubFeedRepository implements FeedRepository {
  @override
  Future<FeedFetchResult> fetchCompanyFeed(
    Company company, {
    Set<FeedSource>? sources,
    bool forceRefresh = false,
  }) async {
    final active = sources ?? FeedSource.values.toSet();
    return FeedFetchResult(
      items: [
        if (active.contains(FeedSource.googleNews))
          FeedItem(
            id: 'aapl-1',
            title: 'Apple unveils next-gen M-series silicon',
            summary: 'New hardware lineup announced.',
            url: 'https://example.com/aapl-1',
            publishedAt: DateTime.utc(2026, 12, 6, 12),
            source: FeedSource.googleNews,
            tags: const {ResearchTag.news},
          ),
        if (active.contains(FeedSource.secEdgar))
          FeedItem(
            id: 'aapl-sec-1',
            title: '10-Q — Quarterly report',
            summary: 'Filed 2026-11-01',
            url: 'https://www.sec.gov/Archives/edgar/data/320193/10q.htm',
            publishedAt: DateTime.utc(2026, 11, 1, 20),
            source: FeedSource.secEdgar,
            tags: const {ResearchTag.secFiling},
          ),
      ],
    );
  }

  @override
  Future<FinancialSnapshot> fetchFinancialSnapshot(
    Company company, {
    bool forceRefresh = false,
  }) async {
    return FinancialSnapshot(
      ticker: company.ticker,
      revenue: const FinancialMetric(
        label: 'Revenue',
        value: 391000000000,
        unit: 'USD',
        periodEnd: '2025-09-27',
        form: '10-K',
      ),
    );
  }
}

void main() {
  testWidgets(
    'quick-pick loads news and Load SEC Filings button loads SEC on demand',
    (tester) async {
      final controller = ResearchController(
        tickerRepository: _StubTickerRepository(),
        feedRepository: _StubFeedRepository(),
      );

      await tester.pumpWidget(CompanyResearchApp(controller: controller));

      expect(find.text('Search any public company'), findsOneWidget);
      expect(find.text('AAPL • Apple Inc.'), findsOneWidget);

      await tester.tap(find.text('AAPL • Apple Inc.'));
      await tester.pumpAndSettle();

      expect(
        find.text('Apple unveils next-gen M-series silicon'),
        findsOneWidget,
      );
      expect(find.text('10-Q — Quarterly report'), findsNothing);

      await tester.tap(find.text('Load SEC Filings (8-K/10-Q/10-K/4)'));
      await tester.pumpAndSettle();

      expect(find.text('10-Q — Quarterly report'), findsOneWidget);
      expect(find.text('CIK 0000320193 • 2 items'), findsOneWidget);

      await tester.tap(find.text('Load Financial Snapshot'));
      await tester.pumpAndSettle();

      expect(find.text('SEC XBRL Financial Snapshot'), findsOneWidget);
      expect(find.text('\$391.00B'), findsOneWidget);
    },
  );

  testWidgets('settings button opens cache retention screen', (tester) async {
    final controller = ResearchController(
      tickerRepository: _StubTickerRepository(),
      feedRepository: _StubFeedRepository(),
    );
    final cacheSettings = CacheSettings();

    await tester.pumpWidget(
      CompanyResearchApp(
        controller: controller,
        cacheSettings: cacheSettings,
        onClearCache: () async {},
      ),
    );

    await tester.tap(find.byTooltip('Settings'));
    await tester.pumpAndSettle();

    expect(find.text('Cache Retention'), findsOneWidget);
    expect(find.text('News & SEC Filings Feed'), findsOneWidget);
    expect(find.text('SEC Financial Snapshot'), findsOneWidget);
    expect(find.text('SEC Ticker Directory'), findsOneWidget);
  });
}
