import 'package:company_research/core/http/app_http_client.dart';
import 'package:company_research/data/sources/sec_financial_snapshot_source.dart';
import 'package:company_research/domain/models/company.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  const apple = Company(ticker: 'AAPL', name: 'Apple Inc.', cik: 320193);

  group('SecFinancialSnapshotSource', () {
    test('extracts and formats latest 10-K/10-Q US-GAAP metrics', () async {
      final client = DefaultAppHttpClient(
        isWeb: false,
        client: MockClient((request) async {
          expect(
            request.url.toString(),
            'https://data.sec.gov/api/xbrl/companyfacts/CIK0000320193.json',
          );
          return http.Response('''
{
  "facts": {
    "us-gaap": {
      "RevenueFromContractWithCustomerExcludingAssessedTax": {
        "units": {
          "USD": [
            {"end": "2024-09-28", "val": 391035000000, "form": "10-K"},
            {"end": "2025-09-27", "val": 416000000000, "form": "10-K"}
          ]
        }
      },
      "NetIncomeLoss": {
        "units": {
          "USD": [
            {"end": "2025-09-27", "val": 102500000000, "form": "10-K"}
          ]
        }
      },
      "EarningsPerShareDiluted": {
        "units": {
          "USD/shares": [
            {"end": "2025-09-27", "val": 6.72, "form": "10-K"}
          ]
        }
      },
      "CashAndCashEquivalentsAtCarryingValue": {
        "units": {
          "USD": [
            {"end": "2025-12-27", "val": 35400000000, "form": "10-Q"}
          ]
        }
      },
      "LongTermDebt": {
        "units": {
          "USD": [
            {"end": "2025-12-27", "val": 91200000000, "form": "10-Q"}
          ]
        }
      }
    }
  }
}
''', 200);
        }),
      );

      final source = SecFinancialSnapshotSource(client);
      final snapshot = await source.fetch(apple);

      expect(snapshot.revenue?.formattedValue, '\$416.00B');
      expect(snapshot.revenue?.periodEnd, '2025-09-27');
      expect(snapshot.netIncome?.formattedValue, '\$102.50B');
      expect(snapshot.epsDiluted?.formattedValue, '\$6.72');
      expect(snapshot.cashAndEquivalents?.formattedValue, '\$35.40B');
      expect(snapshot.totalDebt?.formattedValue, '\$91.20B');
    });
  });
}
