import 'package:company_research/domain/models/company.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('Company', () {
    test('parses SEC EDGAR JSON and formats 10-digit zero-padded CIK', () {
      final company = Company.fromSecJson({
        'cik_str': 320193,
        'ticker': ' aapl ',
        'title': ' Apple Inc. ',
      });

      expect(company.ticker, 'AAPL');
      expect(company.name, 'Apple Inc.');
      expect(company.cik, 320193);
      expect(company.cik10, '0000320193');
      expect(company.toJson(), {
        'cik_str': 320193,
        'ticker': 'AAPL',
        'title': 'Apple Inc.',
      });
    });
  });
}
