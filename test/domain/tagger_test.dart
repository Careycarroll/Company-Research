import 'package:company_research/domain/models/feed_source.dart';
import 'package:company_research/domain/models/research_tag.dart';
import 'package:company_research/domain/services/tagger.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('ResearchTagger.tag', () {
    test('tags SEC EDGAR filings with secFiling and topic tags', () {
      final tags = ResearchTagger.tag(
        source: FeedSource.secEdgar,
        title: '10-Q - Quarterly report with Q3 earnings',
      );
      expect(tags, {ResearchTag.secFiling, ResearchTag.earnings});
    });

    test('tags earnings, guidance, M&A, and analyst keywords', () {
      expect(
        ResearchTagger.tag(
          source: FeedSource.yahooFinance,
          title: 'Apple raises full-year outlook after Q4 EPS beat',
        ),
        {ResearchTag.earnings, ResearchTag.guidance},
      );

      expect(
        ResearchTagger.tag(
          source: FeedSource.googleNews,
          title: 'Tech giant agrees to acquisition of AI startup',
        ),
        {ResearchTag.ma},
      );

      expect(
        ResearchTagger.tag(
          source: FeedSource.googleNews,
          title: 'Analyst upgrades AAPL and raises price target',
        ),
        {ResearchTag.analyst},
      );
    });

    test('defaults to news when no specific category matches', () {
      expect(
        ResearchTagger.tag(
          source: FeedSource.googleNews,
          title: 'Apple opens new retail store in Tokyo',
        ),
        {ResearchTag.news},
      );
    });
  });
}
