import 'package:company_research/domain/models/feed_item.dart';
import 'package:company_research/domain/models/feed_source.dart';
import 'package:company_research/domain/models/research_tag.dart';
import 'package:company_research/domain/services/deduplicator.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('FeedDeduplicator.deduplicate', () {
    final baseTime = DateTime.utc(2026, 12, 6, 12, 0);

    test('merges items with identical canonical URLs', () {
      final items = [
        FeedItem(
          id: '1',
          title: 'Apple reports Q4 earnings beat',
          summary: 'Short summary',
          url: 'https://example.com/apple-q4?utm_source=google',
          publishedAt: baseTime,
          source: FeedSource.googleNews,
          tags: const {ResearchTag.earnings},
        ),
        FeedItem(
          id: '2',
          title: 'Apple Q4 results beat estimates',
          summary: 'Much longer and more detailed summary from Yahoo Finance.',
          url: 'https://example.com/apple-q4/',
          publishedAt: baseTime.subtract(const Duration(minutes: 10)),
          source: FeedSource.yahooFinance,
          tags: const {ResearchTag.news},
        ),
      ];

      final deduped = FeedDeduplicator.deduplicate(items);
      expect(deduped, hasLength(1));
      expect(
        deduped.first.summary,
        'Much longer and more detailed summary from Yahoo Finance.',
      );
      expect(deduped.first.allSources, {
        FeedSource.googleNews,
        FeedSource.yahooFinance,
      });
      expect(deduped.first.tags, {ResearchTag.earnings, ResearchTag.news});
    });

    test('merges near-duplicate titles within 48h window', () {
      final items = [
        FeedItem(
          id: '1',
          title: 'Apple unveils new M5 MacBook Pro lineup - Reuters',
          summary: 'Apple announced new laptops.',
          url: 'https://reuters.com/apple-m5',
          publishedAt: baseTime,
          source: FeedSource.googleNews,
          tags: const {ResearchTag.news},
        ),
        FeedItem(
          id: '2',
          title: 'Apple unveils new M5 MacBook Pro lineup',
          summary: 'Detailed coverage.',
          url: 'https://finance.yahoo.com/news/apple-m5',
          publishedAt: baseTime.subtract(const Duration(hours: 2)),
          source: FeedSource.yahooFinance,
          tags: const {ResearchTag.news},
        ),
      ];

      final deduped = FeedDeduplicator.deduplicate(items);
      expect(deduped, hasLength(1));
      expect(deduped.first.allSources, {
        FeedSource.googleNews,
        FeedSource.yahooFinance,
      });
    });

    test('keeps distinct articles and sorts newest-first', () {
      final older = FeedItem(
        id: '1',
        title: 'Apple files Form 8-K with SEC',
        summary: 'Current report.',
        url: 'https://www.sec.gov/Archives/edgar/data/320193/8k.htm',
        publishedAt: baseTime.subtract(const Duration(days: 3)),
        source: FeedSource.secEdgar,
        tags: const {ResearchTag.secFiling},
      );
      final newer = FeedItem(
        id: '2',
        title: 'Analyst upgrades Apple to Overweight',
        summary: 'Price target raised.',
        url: 'https://finance.yahoo.com/news/aapl-upgrade',
        publishedAt: baseTime,
        source: FeedSource.yahooFinance,
        tags: const {ResearchTag.analyst},
      );

      final deduped = FeedDeduplicator.deduplicate([older, newer]);
      expect(deduped.map((e) => e.id).toList(), ['2', '1']);
    });
  });
}
