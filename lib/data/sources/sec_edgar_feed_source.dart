import '../../core/config/app_config.dart';
import '../../core/http/app_http_client.dart';
import '../../domain/models/company.dart';
import '../../domain/models/feed_item.dart';
import '../../domain/models/feed_source.dart';
import '../parsers/rss_atom_parser.dart';

/// Fetches recent SEC EDGAR filings (`8-K`, `10-Q`, `10-K`, etc.) as an Atom feed.
class SecEdgarFeedSource {
  SecEdgarFeedSource(this._httpClient);

  final AppHttpClient _httpClient;

  static Uri buildUri(Company company, {int count = 40}) {
    return Uri.https('www.sec.gov', '/cgi-bin/browse-edgar', {
      'action': 'getcompany',
      'CIK': company.cik10,
      'type': '',
      'dateb': '',
      'owner': 'include',
      'count': '$count',
      'output': 'atom',
    });
  }

  Future<List<FeedItem>> fetch(Company company) async {
    final response = await _httpClient.get(
      buildUri(company),
      headers: {
        'User-Agent': AppConfig.secUserAgent,
        'Accept': 'application/atom+xml, application/xml, text/xml',
      },
    );
    return RssAtomParser.parse(response.body, source: FeedSource.secEdgar);
  }
}
