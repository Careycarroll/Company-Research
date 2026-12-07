import 'package:company_research/core/http/app_http_client.dart';
import 'package:company_research/data/sources/sec_edgar_feed_source.dart';
import 'package:company_research/domain/models/company.dart';
import 'package:company_research/domain/models/feed_source.dart';
import 'package:company_research/domain/models/research_tag.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  const pltr = Company(
    ticker: 'PLTR',
    name: 'Palantir Technologies Inc.',
    cik: 1321655,
  );

  group('SecEdgarFeedSource', () {
    test(
      'filters to 8-K, 10-Q, 10-K, and Form 4 and excludes other forms',
      () async {
        final client = DefaultAppHttpClient(
          isWeb: false,
          client: MockClient((request) async {
            expect(
              request.url.toString(),
              'https://data.sec.gov/submissions/CIK0001321655.json',
            );
            return http.Response('''
{
  "filings": {
    "recent": {
      "form": ["S-8", "8-K", "4", "10-Q", "144", "10-K"],
      "accessionNumber": [
        "0001321655-26-000001",
        "0001321655-26-000002",
        "0001321655-26-000003",
        "0001321655-26-000004",
        "0001321655-26-000005",
        "0001321655-26-000006"
      ],
      "filingDate": [
        "2026-12-05",
        "2026-12-04",
        "2026-12-03",
        "2026-11-10",
        "2026-11-05",
        "2026-02-20"
      ],
      "acceptanceDateTime": [
        "2026-12-05T16:00:00.000Z",
        "2026-12-04T21:05:00.000Z",
        "2026-12-03T18:00:00.000Z",
        "2026-11-10T21:00:00.000Z",
        "2026-11-05T14:00:00.000Z",
        "2026-02-20T22:00:00.000Z"
      ],
      "primaryDocument": [
        "s8.htm",
        "pltr-8k.htm",
        "xslF345X05/form4.xml",
        "pltr-10q.htm",
        "form144.xml",
        "pltr-10k.htm"
      ],
      "primaryDocDescription": [
        "S-8",
        "8-K",
        "FORM 4",
        "10-Q",
        "144",
        "10-K"
      ],
      "items": [
        [],
        ["2.02", "9.01"],
        [],
        [],
        [],
        []
      ]
    }
  }
}
''', 200);
          }),
        );

        final source = SecEdgarFeedSource(client);
        final items = await source.fetch(pltr);

        expect(items, hasLength(4));
        expect(items[0].title, '8-K — Current report (Items 2.02, 9.01)');
        expect(
          items[0].url,
          'https://www.sec.gov/Archives/edgar/data/1321655/000132165526000002/pltr-8k.htm',
        );
        expect(items[0].source, FeedSource.secEdgar);
        expect(items[0].tags, contains(ResearchTag.secFiling));

        expect(items[1].title, 'Form 4 — Insider ownership change');
        expect(items[2].title, '10-Q — Quarterly report');
        expect(
          items[2].tags,
          containsAll([ResearchTag.secFiling, ResearchTag.earnings]),
        );
        expect(items[3].title, '10-K — Annual report');
      },
    );

    test('caps Form 4 items so 10-Q and 10-K filings are not crowded out', () {
      final recent = {
        'form': ['4', '4', '4', '10-Q'],
        'accessionNumber': ['1', '2', '3', '4'],
        'filingDate': ['2026-12-01', '2026-12-01', '2026-12-01', '2026-11-01'],
        'acceptanceDateTime': [
          '2026-12-01T12:00:00Z',
          '2026-12-01T11:00:00Z',
          '2026-12-01T10:00:00Z',
          '2026-11-01T10:00:00Z',
        ],
        'primaryDocument': ['a.xml', 'b.xml', 'c.xml', '10q.htm'],
        'primaryDocDescription': ['4', '4', '4', '10-Q'],
        'items': [[], [], [], []],
      };

      final items = SecEdgarFeedSource.parseRecentFilings(
        recent,
        cik: 1321655,
        maxItems: 3,
        maxForm4Items: 2,
      );

      expect(items, hasLength(3));
      expect(items.last.title, '10-Q — Quarterly report');
    });
  });
}
