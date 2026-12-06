import 'package:company_research/domain/models/company.dart';
import 'package:company_research/domain/models/feed_item.dart';
import 'package:company_research/domain/models/feed_source.dart';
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
  @override
  Future<FeedFetchResult> fetchCompanyFeed(
    Company company, {
    Set<FeedSource>? sources,
  }) async {
    return FeedFetchResult(
      items: [
        FeedItem(
          id: '1',
          title: 'Apple Q4 Earnings',
          summary: 'Strong quarter',
          url: 'https://example.com/1',
          publishedAt: DateTime.utc(2026, 12, 6, 12),
          source: FeedSource.yahooFinance,
          tags: const {ResearchTag.earnings},
        ),
        FeedItem(
          id: '2',
          title: 'Form 8-K',
          summary: 'SEC filing',
          url: 'https://www.sec.gov/8k',
          publishedAt: DateTime.utc(2026, 12, 5, 12),
          source: FeedSource.secEdgar,
          tags: const {ResearchTag.secFiling},
        ),
      ],
    );
  }
}

void main() {
  group('ResearchController', () {
    test(
      'resolves company, loads feed, and filters by source and tag',
      () async {
        final controller = ResearchController(
          tickerRepository: _FakeTickerRepository(),
          feedRepository: _FakeFeedRepository(),
        );

        await controller.submitQuery('AAPL');
        expect(controller.selectedCompany?.ticker, 'AAPL');
        expect(controller.filteredItems, hasLength(2));

        controller.toggleSource(FeedSource.secEdgar);
        expect(controller.filteredItems.map((e) => e.id).toList(), ['2']);

        controller.clearFilters();
        controller.toggleTag(ResearchTag.earnings);
        expect(controller.filteredItems.map((e) => e.id).toList(), ['1']);
      },
    );
  });
}
