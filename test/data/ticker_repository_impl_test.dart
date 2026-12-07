import 'package:company_research/core/http/app_http_client.dart';
import 'package:company_research/data/repositories/ticker_repository_impl.dart';
import 'package:company_research/data/sources/sec_edgar_ticker_source.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  group('TickerRepositoryImpl', () {
    test(
      'loads SEC EDGAR JSON, caches it, and ranks ticker matches first',
      () async {
        var calls = 0;
        final client = DefaultAppHttpClient(
          isWeb: false,
          client: MockClient((_) async {
            calls++;
            return http.Response(
              '{"0":{"cik_str":320193,"ticker":"AAPL","title":"Apple Inc."},'
              '"1":{"cik_str":12345,"ticker":"APLD","title":"Applied Digital Corp"}}',
              200,
            );
          }),
        );

        final repo = TickerRepositoryImpl(SecEdgarTickerSource(client));

        // Resolve exact awaits full SEC load for unbundled tickers like APLD.
        final apld = await repo.resolveExact('APLD');
        expect(apld?.name, 'Applied Digital Corp');

        // Subsequent search uses the warmed cache and ranks prefix before substring.
        final results = await repo.search('apl');
        expect(results.map((c) => c.ticker).toList(), ['APLD', 'AAPL']);

        final apple = await repo.resolveExact('aapl');
        expect(apple?.name, 'Apple Inc.');
        expect(apple?.cik10, '0000320193');
        expect(calls, 1);
      },
    );

    test('returns bundled fallback results immediately without blocking on network', () async {
      final client = DefaultAppHttpClient(
        isWeb: false,
        client: MockClient((_) async {
          await Future<void>.delayed(const Duration(seconds: 5));
          return http.Response('{}', 200);
        }),
      );

      final repo = TickerRepositoryImpl(SecEdgarTickerSource(client));
      final matches = await repo.search('NVIDIA');

      expect(matches.first.ticker, 'NVDA');
    });

    test('falls back to bundledTickers when remote fetch fails', () async {
      final client = DefaultAppHttpClient(
        isWeb: false,
        client: MockClient((_) async => http.Response('error', 503)),
      );

      final repo = TickerRepositoryImpl(SecEdgarTickerSource(client));
      final matches = await repo.search('NVIDIA');

      expect(repo.isUsingFallback, isTrue);
      expect(matches.first.ticker, 'NVDA');
    });
  });
}
