import 'feed_source.dart';
import 'research_tag.dart';

/// Normalized article or filing entry in a company's research feed.
class FeedItem {
  const FeedItem({
    required this.id,
    required this.title,
    required this.summary,
    required this.url,
    required this.publishedAt,
    required this.source,
    required this.tags,
    this.secondarySources = const {},
  });

  final String id;
  final String title;
  final String summary;
  final String url;
  final DateTime publishedAt;
  final FeedSource source;
  final Set<ResearchTag> tags;

  /// Additional sources that reported the same deduplicated item.
  final Set<FeedSource> secondarySources;

  Set<FeedSource> get allSources => {source, ...secondarySources};

  FeedItem copyWith({
    String? id,
    String? title,
    String? summary,
    String? url,
    DateTime? publishedAt,
    FeedSource? source,
    Set<ResearchTag>? tags,
    Set<FeedSource>? secondarySources,
  }) {
    return FeedItem(
      id: id ?? this.id,
      title: title ?? this.title,
      summary: summary ?? this.summary,
      url: url ?? this.url,
      publishedAt: publishedAt ?? this.publishedAt,
      source: source ?? this.source,
      tags: tags ?? this.tags,
      secondarySources: secondarySources ?? this.secondarySources,
    );
  }

  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      other is FeedItem &&
          runtimeType == other.runtimeType &&
          id == other.id &&
          url == other.url &&
          source == other.source;

  @override
  int get hashCode => Object.hash(id, url, source);
}
