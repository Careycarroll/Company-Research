/// Deterministic topic categories assigned to research feed items.
enum ResearchTag {
  secFiling('SEC Filing'),
  earnings('Earnings'),
  guidance('Guidance'),
  ma('M&A'),
  analyst('Analyst'),
  news('News');

  const ResearchTag(this.label);

  final String label;
}
