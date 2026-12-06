import 'package:company_research/domain/models/company.dart';
import 'package:company_research/domain/models/feed_item.dart';
import 'package:company_research/domain/models/feed_source.dart';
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
  }) async {
    return FeedFetchResult(
      items: [
        FeedItem(
          id: 'aapl-1',
          title: 'Apple unveils next-gen M-series silicon',
          summary: 'New hardware lineup announced.',
          url: 'https://example.com/aapl-1',
          publishedAt: DateTime.utc(2026, 12, 6, 12),
          source: FeedSource.googleNews,
          tags: const {ResearchTag.news},
        ),
      ],
    );
  }
}

void main() {
  testWidgets('quick-pick company chip loads research feed', (tester) async {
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
    expect(find.text('CIK 0000320193 • 1 items'), findsOneWidget);
  });
}
