import 'package:company_research/core/http/app_http_client.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  group('DefaultAppHttpClient', () {
    test('fetches directly with headers on native platforms', () async {
      Uri? capturedUri;
      Map<String, String>? capturedHeaders;

      final client = DefaultAppHttpClient(
        isWeb: false,
        client: MockClient((request) async {
          capturedUri = request.url;
          capturedHeaders = request.headers;
          return http.Response('ok', 200);
        }),
      );

      final response = await client.get(
        Uri.parse('https://www.sec.gov/files/company_tickers.json'),
        headers: {'User-Agent': 'CompanyResearch/1.0'},
      );

      expect(response.statusCode, 200);
      expect(response.body, 'ok');
      expect(
        capturedUri.toString(),
        'https://www.sec.gov/files/company_tickers.json',
      );
      expect(capturedHeaders?['User-Agent'], 'CompanyResearch/1.0');
    });

    test('routes through CORS proxy and strips User-Agent on Web', () async {
      Uri? capturedUri;
      Map<String, String>? capturedHeaders;

      final client = DefaultAppHttpClient(
        isWeb: true,
        corsProxyUrl: 'https://proxy.example.com/?url=',
        client: MockClient((request) async {
          capturedUri = request.url;
          capturedHeaders = request.headers;
          return http.Response('<rss/>', 200);
        }),
      );

      await client.get(
        Uri.parse('https://news.google.com/rss/search?q=AAPL'),
        headers: {
          'User-Agent': 'CompanyResearch/1.0',
          'Accept': 'application/xml',
        },
      );

      expect(
        capturedUri.toString(),
        'https://proxy.example.com/?url=https%3A%2F%2Fnews.google.com%2Frss%2Fsearch%3Fq%3DAAPL',
      );
      expect(capturedHeaders?.containsKey('User-Agent'), isFalse);
      expect(capturedHeaders?['Accept'], 'application/xml');
    });

    test('falls back to second Web proxy when first fails', () async {
      final attemptedHosts = <String>[];

      final client = DefaultAppHttpClient(
        isWeb: true,
        corsProxyUrl: '',
        webCorsProxies: const [
          'https://proxy-one.example/?url=',
          'https://proxy-two.example/?url=',
        ],
        client: MockClient((request) async {
          attemptedHosts.add(request.url.host);
          if (request.url.host == 'proxy-one.example') {
            return http.Response('rate limited', 429);
          }
          return http.Response('<rss/>', 200);
        }),
      );

      final response = await client.get(
        Uri.parse('https://news.google.com/rss/search?q=PLTR'),
      );

      expect(response.statusCode, 200);
      expect(attemptedHosts, ['proxy-one.example', 'proxy-two.example']);
    });

    test('falls back to second Web proxy when first fails', () async {
      final attemptedHosts = <String>[];

      final client = DefaultAppHttpClient(
        isWeb: true,
        corsProxyUrl: '',
        webCorsProxies: const [
          'https://proxy-one.example/?url=',
          'https://proxy-two.example/?url=',
        ],
        client: MockClient((request) async {
          attemptedHosts.add(request.url.host);
          if (request.url.host == 'proxy-one.example') {
            return http.Response('rate limited', 429);
          }
          return http.Response('<rss/>', 200);
        }),
      );

      final response = await client.get(
        Uri.parse('https://news.google.com/rss/search?q=PLTR'),
      );

      expect(response.statusCode, 200);
      expect(attemptedHosts, ['proxy-one.example', 'proxy-two.example']);
    });

    test('flags isCorsLikely when Web request throws ClientException without proxy', () async {
      final client = DefaultAppHttpClient(
        isWeb: true,
        corsProxyUrl: '',
        webCorsProxies: const [],
        client: MockClient((_) async {
          throw http.ClientException('XMLHttpRequest error');
        }),
      );

      await expectLater(
        () => client.get(Uri.parse('https://example.com/feed.xml')),
        throwsA(
          isA<HttpFetchException>().having(
            (e) => e.isCorsLikely,
            'isCorsLikely',
            isTrue,
          ),
        ),
      );
    });

    test(
      'throws HttpFetchException with statusCode on non-2xx responses',
      () async {
        final client = DefaultAppHttpClient(
          isWeb: false,
          client: MockClient((_) async => http.Response('forbidden', 403)),
        );

        await expectLater(
          () => client.get(Uri.parse('https://www.sec.gov/test')),
          throwsA(
            isA<HttpFetchException>().having(
              (e) => e.statusCode,
              'statusCode',
              403,
            ),
          ),
        );
      },
    );
  });
}
