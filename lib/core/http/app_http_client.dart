import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

import '../config/app_config.dart';

/// Lightweight HTTP response returned by [AppHttpClient].
class HttpResponse {
  const HttpResponse({
    required this.statusCode,
    required this.body,
    this.headers = const {},
  });

  final int statusCode;
  final String body;
  final Map<String, String> headers;
}

/// Exception thrown when an HTTP GET fails or returns a non-2xx status code.
class HttpFetchException implements Exception {
  const HttpFetchException({
    required this.message,
    required this.uri,
    this.statusCode,
    this.isCorsLikely = false,
  });

  final String message;
  final Uri uri;
  final int? statusCode;
  final bool isCorsLikely;

  @override
  String toString() =>
      'HttpFetchException(statusCode: $statusCode, isCorsLikely: $isCorsLikely, uri: $uri, message: $message)';
}

/// Platform-aware HTTP client abstraction (direct on native, proxy-capable on Web).
abstract interface class AppHttpClient {
  Future<HttpResponse> get(
    Uri uri, {
    Map<String, String>? headers,
    Duration? timeout,
  });

  void close();
}

/// Default [AppHttpClient] backed by `package:http`.
class DefaultAppHttpClient implements AppHttpClient {
  DefaultAppHttpClient({
    http.Client? client,
    bool? isWeb,
    String? corsProxyUrl,
    Duration? defaultTimeout,
  }) : _client = client ?? http.Client(),
       _isWeb = isWeb ?? kIsWeb,
       _corsProxyUrl = (corsProxyUrl ?? AppConfig.corsProxyUrl).trim(),
       _defaultTimeout = defaultTimeout ?? AppConfig.requestTimeout;

  final http.Client _client;
  final bool _isWeb;
  final String _corsProxyUrl;
  final Duration _defaultTimeout;

  /// Resolves the target URI, routing through [_corsProxyUrl] on Web when set.
  Uri resolveRequestUri(Uri target) {
    if (!_isWeb || _corsProxyUrl.isEmpty) {
      return target;
    }
    return Uri.parse('$_corsProxyUrl${Uri.encodeComponent(target.toString())}');
  }

  /// Strips browser-forbidden headers (such as `User-Agent`) on Web requests.
  Map<String, String> resolveHeaders(Map<String, String>? headers) {
    if (headers == null || headers.isEmpty) return const {};
    if (!_isWeb) return headers;

    return Map.fromEntries(
      headers.entries.where((e) => e.key.toLowerCase() != 'user-agent'),
    );
  }

  @override
  Future<HttpResponse> get(
    Uri uri, {
    Map<String, String>? headers,
    Duration? timeout,
  }) async {
    final effectiveUri = resolveRequestUri(uri);
    final effectiveHeaders = resolveHeaders(headers);
    final effectiveTimeout = timeout ?? _defaultTimeout;

    try {
      final response = await _client
          .get(effectiveUri, headers: effectiveHeaders)
          .timeout(effectiveTimeout);

      if (response.statusCode < 200 || response.statusCode >= 300) {
        throw HttpFetchException(
          message: 'HTTP ${response.statusCode} while fetching $uri',
          uri: uri,
          statusCode: response.statusCode,
        );
      }

      return HttpResponse(
        statusCode: response.statusCode,
        body: response.body,
        headers: response.headers,
      );
    } on HttpFetchException {
      rethrow;
    } on http.ClientException catch (error) {
      final corsLikely = _isWeb && _corsProxyUrl.isEmpty;
      throw HttpFetchException(
        message: corsLikely
            ? 'Network request blocked by browser CORS policy. Configure CORS_PROXY_URL for Web.'
            : 'Network error: ${error.message}',
        uri: uri,
        isCorsLikely: corsLikely,
      );
    } catch (error) {
      throw HttpFetchException(message: 'Request failed: $error', uri: uri);
    }
  }

  @override
  void close() {
    _client.close();
  }
}
