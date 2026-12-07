import 'package:company_research/core/http/app_http_client.dart';
import 'package:company_research/data/cache/research_cache.dart';
import 'package:company_research/data/repositories/feed_repository_impl.dart';
import 'package:company_research/domain/models/company.dart';
import 'package:company_research/domain/models/feed_source.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  const apple = Company(ticker: 'AAPL', name: 'Apple Inc.', cik: 320193);

  group('FeedRepositoryImpl', () {
    test('fetches all sources, deduplicates overlaps, and preserves partial errors', () async {
      final client = DefaultAppHttpClient(
        isWeb: false,
        client: MockClient((request) async {
          final host = request.url.host;
          if (host == 'news.google.com') {
            return http.Response('''
<rss version="2.0"><channel>
  <item>
    <title>Apple reports record Q4 earnings</title>
    <link>https://example.com/apple-q4?utm_source=google</link>
    <description>Short</description>
    <pubDate>Sun, 06 Dec 2026 12:00:00 GMT</pubDate>
  </item>
</channel></rss>''', 200);
          }
          if (host == 'feeds.finance.yahoo.com') {
            return http.Response('''
<rss version="2.0"><channel>
  <item>
    <title>Apple reports record Q4 earnings</title>
    <link>https://example.com/apple-q4</link>
    <description>Detailed Yahoo Finance coverage of Apple Q4 earnings.</description>
    <pubDate>Sun, 06 Dec 2026 12:00:00 GMT</pubDate>
  </item>
</channel></rss>''', 200);
          }
          return http.Response('rate limited', 429);
        }),
      );

      final repo = FeedRepositoryImpl.fromHttpClient(client);
      final result = await repo.fetchCompanyFeed(
        apple,
        sources: const {
          FeedSource.googleNews,
          FeedSource.yahooFinance,
          FeedSource.secEdgar,
        },
      );

      expect(result.items, hasLength(1));
      expect(result.items.first.allSources, {
        FeedSource.googleNews,
        FeedSource.yahooFinance,
      });
      expect(
        result.items.first.summary,
        'Detailed Yahoo Finance coverage of Apple Q4 earnings.',
      );
      expect(result.sourceErrors.keys, [FeedSource.secEdgar]);
    });

    test(
      'serves cached feed within TTL and bypasses cache on forceRefresh',
      () async {
        var networkCalls = 0;
        final client = DefaultAppHttpClient(
          isWeb: false,
          client: MockClient((_) async {
            networkCalls++;
            return http.Response('''
<rss version="2.0"><channel>
  <item>
    <title>Apple headline #$networkCalls</title>
    <link>https://example.com/apple-$networkCalls</link>
    <pubDate>Sun, 06 Dec 2026 12:00:00 GMT</pubDate>
  </item>
</channel></rss>''', 200);
          }),
        );

        final repo = FeedRepositoryImpl.fromHttpClient(
          client,
          cache: InMemoryResearchCache(),
        );

        final first = await repo.fetchCompanyFeed(
          apple,
          sources: const {FeedSource.yahooFinance},
        );
        expect(first.items.first.title, 'Apple headline #1');
        expect(networkCalls, 1);

        final second = await repo.fetchCompanyFeed(
          apple,
          sources: const {FeedSource.yahooFinance},
        );
        expect(second.items.first.title, 'Apple headline #1');
        expect(networkCalls, 1);

        final forced = await repo.fetchCompanyFeed(
          apple,
          sources: const {FeedSource.yahooFinance},
          forceRefresh: true,
        );
        expect(forced.items.first.title, 'Apple headline #2');
        expect(networkCalls, 2);
      },
    );

    test(
      'serves cached feed within TTL and bypasses cache on forceRefresh',
      () async {
        var networkCalls = 0;
        final client = DefaultAppHttpClient(
          isWeb: false,
          client: MockClient((_) async {
            networkCalls++;
            return http.Response('''
<rss version="2.0"><channel>
  <item>
    <title>Apple headline #$networkCalls</title>
    <link>https://example.com/apple-$networkCalls</link>
    <pubDate>Sun, 06 Dec 2026 12:00:00 GMT</pubDate>
  </item>
</channel></rss>''', 200);
          }),
        );

        final repo = FeedRepositoryImpl.fromHttpClient(
          client,
          cache: InMemoryResearchCache(),
        );

        final first = await repo.fetchCompanyFeed(
          apple,
          sources: const {FeedSource.yahooFinance},
        );
        expect(first.items.first.title, 'Apple headline #1');
        expect(networkCalls, 1);

        final second = await repo.fetchCompanyFeed(
          apple,
          sources: const {FeedSource.yahooFinance},
        );
        expect(second.items.first.title, 'Apple headline #1');
        expect(networkCalls, 1);

        final forced = await repo.fetchCompanyFeed(
          apple,
          sources: const {FeedSource.yahooFinance},
          forceRefresh: true,
        );
        expect(forced.items.first.title, 'Apple headline #2');
        expect(networkCalls, 2);
      },
    );
  });
}
