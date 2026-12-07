import 'package:company_research/domain/models/company.dart';
import 'package:company_research/domain/models/feed_item.dart';
import 'package:company_research/domain/models/feed_source.dart';
import 'package:company_research/domain/models/financial_snapshot.dart';
import 'package:company_research/domain/models/research_tag.dart';
import 'package:company_research/domain/repositories/feed_repository.dart';
import 'package:company_research/domain/repositories/ticker_repository.dart';
import 'package:company_research/state/research_controller.dart';
import 'package:flutter_test/flutter_test.dart';

class _FakeTickerRepository implements TickerRepository {
  static const apple = Company(ticker: 'AAPL', name: 'Apple Inc.', cik: 320193);

  @override
  Future<Company?> resolveExact(String tickerOrName) async {
    if (tickerOrName.toUpperCase() == 'AAPL') return apple;
    return null;
  }

  @override
  Future<List<Company>> search(String query, {int limit = 15}) async {
    if (query.toLowerCase().contains('app')) return const [apple];
    return const [];
  }
}

class _FakeFeedRepository implements FeedRepository {
  final List<Set<FeedSource>?> requestedSources = [];

  @override
  Future<FeedFetchResult> fetchCompanyFeed(
    Company company, {
    Set<FeedSource>? sources,
    bool forceRefresh = false,
  }) async {
    requestedSources.add(sources);
    final active = sources ?? FeedSource.values.toSet();
    final items = <FeedItem>[
      if (active.contains(FeedSource.yahooFinance))
        FeedItem(
          id: '1',
          title: 'Apple Q4 Earnings',
          summary: 'Strong quarter',
          url: 'https://example.com/1',
          publishedAt: DateTime.utc(2026, 12, 6, 12),
          source: FeedSource.yahooFinance,
          tags: const {ResearchTag.earnings},
        ),
      if (active.contains(FeedSource.secEdgar))
        FeedItem(
          id: '2',
          title: '8-K — Current report',
          summary: 'SEC filing',
          url: 'https://www.sec.gov/8k',
          publishedAt: DateTime.utc(2026, 12, 5, 12),
          source: FeedSource.secEdgar,
          tags: const {ResearchTag.secFiling},
        ),
    ];
    return FeedFetchResult(items: items);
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
  group('ResearchController', () {
    test(
      'loads news by default, loads SEC on demand, and filters by source/tag',
      () async {
        final feedRepo = _FakeFeedRepository();
        final controller = ResearchController(
          tickerRepository: _FakeTickerRepository(),
          feedRepository: feedRepo,
        );

        await controller.submitQuery('AAPL');
        expect(controller.selectedCompany?.ticker, 'AAPL');
        expect(controller.secLoaded, isFalse);
        expect(controller.filteredItems.map((e) => e.id).toList(), ['1']);
        expect(feedRepo.requestedSources.last, {
          FeedSource.googleNews,
          FeedSource.yahooFinance,
          FeedSource.pressReleases,
          FeedSource.seekingAlpha,
          FeedSource.economist,
        });

        await controller.loadSecFilings();
        expect(controller.secLoaded, isTrue);
        expect(controller.filteredItems, hasLength(2));

        await controller.loadFinancialSnapshot();
        expect(
          controller.financialSnapshot?.revenue?.formattedValue,
          '\$391.00B',
        );

        controller.toggleSource(FeedSource.secEdgar);
        expect(controller.filteredItems.map((e) => e.id).toList(), ['2']);

        controller.clearFilters();
        controller.toggleTag(ResearchTag.earnings);
        expect(controller.filteredItems.map((e) => e.id).toList(), ['1']);
      },
    );
  });
}
