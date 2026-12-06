/// Application-wide configuration constants and build-time environment flags.
abstract final class AppConfig {
  /// Descriptive User-Agent required by SEC EDGAR fair-access guidelines.
  static const String secUserAgent =
      'CompanyResearch/1.0 (https://github.com/Careycarroll/Company-Research)';

  /// Optional CORS proxy prefix for Web builds, passed via
  /// `--dart-define=CORS_PROXY_URL=https://your-proxy.example/?url=`.
  static const String corsProxyUrl = String.fromEnvironment('CORS_PROXY_URL');

  /// Default timeout for network requests.
  static const Duration requestTimeout = Duration(seconds: 15);
}
