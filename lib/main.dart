import 'dart:async';

import 'package:material_ui/material_ui.dart';

import 'core/http/app_http_client.dart';
import 'core/theme/app_theme.dart';
import 'data/cache/cache_settings.dart';
import 'data/cache/research_cache.dart';
import 'data/repositories/feed_repository_impl.dart';
import 'data/repositories/ticker_repository_impl.dart';
import 'data/sources/sec_edgar_ticker_source.dart';
import 'state/research_controller.dart';
import 'ui/screens/research_home_screen.dart';

void main() {
  final httpClient = DefaultAppHttpClient();
  final cache = SharedPrefsResearchCache();
  final cacheSettings = CacheSettings();
  unawaited(cacheSettings.load());

  final tickerRepository = TickerRepositoryImpl(
    SecEdgarTickerSource(httpClient),
    cache: cache,
    cacheTtlProvider: () => cacheSettings.tickerTtl,
  )..warmUp();

  final feedRepository = FeedRepositoryImpl.fromHttpClient(
    httpClient,
    cache: cache,
    feedTtlProvider: () => cacheSettings.feedTtl,
    snapshotTtlProvider: () => cacheSettings.snapshotTtl,
  );

  final controller = ResearchController(
    tickerRepository: tickerRepository,
    feedRepository: feedRepository,
  );

  runApp(
    CompanyResearchApp(
      controller: controller,
      cacheSettings: cacheSettings,
      onClearCache: cache.clearAll,
    ),
  );
}

/// Root widget for the Company-Research application.
class CompanyResearchApp extends StatelessWidget {
  const CompanyResearchApp({
    super.key,
    required this.controller,
    this.cacheSettings,
    this.onClearCache,
    this.onOpenUrl,
  });

  final ResearchController controller;
  final CacheSettings? cacheSettings;
  final Future<void> Function()? onClearCache;
  final Future<bool> Function(Uri uri)? onOpenUrl;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Company Research',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      darkTheme: AppTheme.dark,
      home: ResearchHomeScreen(
        controller: controller,
        cacheSettings: cacheSettings,
        onClearCache: onClearCache,
        onOpenUrl: onOpenUrl,
      ),
    );
  }
}
