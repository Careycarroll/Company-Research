/// Supported live research feed providers.
enum FeedSource {
  googleNews('Google News'),
  yahooFinance('Yahoo Finance'),
  secEdgar('SEC EDGAR');

  const FeedSource(this.label);

  final String label;
}
