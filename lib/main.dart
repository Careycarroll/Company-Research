import 'package:material_ui/material_ui.dart';

import 'core/http/app_http_client.dart';
import 'core/theme/app_theme.dart';
import 'data/repositories/feed_repository_impl.dart';
import 'data/repositories/ticker_repository_impl.dart';
import 'data/sources/sec_edgar_ticker_source.dart';
import 'state/research_controller.dart';
import 'ui/screens/research_home_screen.dart';

void main() {
  final httpClient = DefaultAppHttpClient();
  final tickerRepository = TickerRepositoryImpl(
    SecEdgarTickerSource(httpClient),
  )..warmUp();
  final feedRepository = FeedRepositoryImpl.fromHttpClient(httpClient);
  final controller = ResearchController(
    tickerRepository: tickerRepository,
    feedRepository: feedRepository,
  );

  runApp(CompanyResearchApp(controller: controller));
}

/// Root widget for the Company-Research application.
class CompanyResearchApp extends StatelessWidget {
  const CompanyResearchApp({
    super.key,
    required this.controller,
    this.onOpenUrl,
  });

  final ResearchController controller;
  final Future<bool> Function(Uri uri)? onOpenUrl;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Company Research',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      darkTheme: AppTheme.dark,
      home: ResearchHomeScreen(controller: controller, onOpenUrl: onOpenUrl),
    );
  }
}
