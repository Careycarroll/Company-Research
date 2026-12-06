import 'package:company_research/data/parsers/rss_atom_parser.dart';
import 'package:company_research/domain/models/feed_source.dart';
import 'package:company_research/domain/models/research_tag.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('RssAtomParser.parse', () {
    test('parses RSS 2.0 items and sanitizes HTML descriptions', () {
      const rssXml = '''
<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0">
  <channel>
    <title>Yahoo Finance</title>
    <item>
      <title>Apple Q4 earnings beat expectations</title>
      <link>https://finance.yahoo.com/news/apple-q4.html</link>
      <description>&lt;p&gt;Apple reported strong &lt;b&gt;EPS&lt;/b&gt; growth.&lt;/p&gt;</description>
      <pubDate>Sun, 06 Dec 2026 14:30:00 GMT</pubDate>
      <guid>yahoo-apple-q4</guid>
    </item>
  </channel>
</rss>
''';

      final items = RssAtomParser.parse(
        rssXml,
        source: FeedSource.yahooFinance,
      );

      expect(items, hasLength(1));
      final item = items.first;
      expect(item.id, 'yahoo-apple-q4');
      expect(item.title, 'Apple Q4 earnings beat expectations');
      expect(item.summary, 'Apple reported strong EPS growth.');
      expect(item.url, 'https://finance.yahoo.com/news/apple-q4.html');
      expect(item.publishedAt, DateTime.utc(2026, 12, 6, 14, 30, 0));
      expect(item.source, FeedSource.yahooFinance);
      expect(item.tags, contains(ResearchTag.earnings));
    });

    test('parses SEC EDGAR Atom entries and assigns secFiling tag', () {
      const atomXml = '''
<?xml version="1.0" encoding="ISO-8859-1"?>
<feed xmlns="http://www.w3.org/2005/Atom">
  <title>AAPL (0000320193)</title>
  <entry>
    <title>10-K - Annual report [Section 13 and 15(d), not S-K Item 405]</title>
    <link rel="alternate" type="text/html" href="https://www.sec.gov/Archives/edgar/data/320193/10k.htm"/>
    <summary type="html">&lt;b&gt;Filed:&lt;/b&gt; 2026-11-01</summary>
    <updated>2026-11-01T16:15:00-04:00</updated>
    <id>urn:tag:sec.gov,2008:accession-number=0000320193-26-000100</id>
  </entry>
</feed>
''';

      final items = RssAtomParser.parse(atomXml, source: FeedSource.secEdgar);

      expect(items, hasLength(1));
      final item = items.first;
      expect(
        item.url,
        'https://www.sec.gov/Archives/edgar/data/320193/10k.htm',
      );
      expect(item.summary, 'Filed: 2026-11-01');
      expect(item.publishedAt, DateTime.utc(2026, 11, 1, 20, 15, 0));
      expect(
        item.tags,
        containsAll([ResearchTag.secFiling, ResearchTag.earnings]),
      );
    });
  });
}
