import 'package:company_research/core/utils/date_parser.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('DateParser.tryParse', () {
    test('parses ISO 8601 UTC and offset timestamps', () {
      expect(
        DateParser.tryParse('2026-12-06T14:30:00Z'),
        DateTime.utc(2026, 12, 6, 14, 30, 0),
      );
      expect(
        DateParser.tryParse('2026-12-06T09:30:00-05:00'),
        DateTime.utc(2026, 12, 6, 14, 30, 0),
      );
    });

    test('parses RFC 822 timestamps with GMT and numeric offsets', () {
      expect(
        DateParser.tryParse('Sun, 06 Dec 2026 14:30:00 GMT'),
        DateTime.utc(2026, 12, 6, 14, 30, 0),
      );
      expect(
        DateParser.tryParse('Sun, 06 Dec 2026 09:30:00 -0500'),
        DateTime.utc(2026, 12, 6, 14, 30, 0),
      );
      expect(
        DateParser.tryParse('06 Dec 2026 09:30 EST'),
        DateTime.utc(2026, 12, 6, 14, 30, 0),
      );
    });

    test('returns null for null, blank, or invalid strings', () {
      expect(DateParser.tryParse(null), isNull);
      expect(DateParser.tryParse('   '), isNull);
      expect(DateParser.tryParse('not a date'), isNull);
    });
  });
}
