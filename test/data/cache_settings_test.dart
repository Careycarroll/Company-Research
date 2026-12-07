import 'package:company_research/data/cache/cache_settings.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  group('CacheSettings', () {
    test('loads defaults, persists updates, and formats labels', () async {
      SharedPreferences.setMockInitialValues({});

      final settings = CacheSettings();
      await settings.load();

      expect(settings.feedCacheMinutes, 15);
      expect(settings.snapshotCacheDays, 1);
      expect(settings.tickerCacheDays, 7);

      await settings.setFeedCacheMinutes(24 * 60);
      await settings.setSnapshotCacheDays(14);
      await settings.setTickerCacheDays(30);

      final reloaded = CacheSettings();
      await reloaded.load();
      expect(reloaded.feedTtl, const Duration(days: 1));
      expect(reloaded.snapshotTtl, const Duration(days: 14));
      expect(reloaded.tickerTtl, const Duration(days: 30));

      expect(CacheSettings.formatMinutesLabel(15), '15 min');
      expect(CacheSettings.formatMinutesLabel(60), '1 hour');
      expect(CacheSettings.formatMinutesLabel(24 * 60), '1 day');
      expect(CacheSettings.formatDaysLabel(7), '7 days');
    });
  });
}
