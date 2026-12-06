import 'package:company_research/core/utils/text_sanitizer.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('TextSanitizer.stripHtml', () {
    test('strips tags, decodes named/numeric entities, and normalizes space', () {
      const raw =
          '<p>Apple &amp; Microsoft&#39;s Q4&nbsp;results &#x2014; <b>strong</b></p>';
      expect(
        TextSanitizer.stripHtml(raw),
        "Apple & Microsoft's Q4 results — strong",
      );
    });

    test('returns empty string for empty input', () {
      expect(TextSanitizer.stripHtml(''), '');
    });
  });

  group('TextSanitizer.normalizeUrl', () {
    test('strips tracking params, lowercases host, and trims trailing slash', () {
      const raw =
          'HTTPS://Example.COM/news/apple-q4/?utm_source=rss&utm_medium=feed&id=42&fbclid=abc';
      expect(
        TextSanitizer.normalizeUrl(raw),
        'https://example.com/news/apple-q4?id=42',
      );
    });

    test('preserves root path slash', () {
      expect(
        TextSanitizer.normalizeUrl('https://example.com/'),
        'https://example.com/',
      );
    });
  });
}
