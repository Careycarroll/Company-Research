# Web CORS Proxy Setup (Cloudflare Worker — Free Tier)

Browsers block direct requests from GitHub Pages (`https://careycarroll.github.io/Company-Research/`) to Google News, Yahoo Finance, and SEC EDGAR because those servers do not send `Access-Control-Allow-Origin` headers. Public free proxies (`corsproxy.io`, `allorigins.win`) are frequently rate-limited or down (e.g., `522`).

A **Cloudflare Worker** (free tier: 100,000 requests/day) takes ~2 minutes to deploy and reliably proxies all three feeds, including SEC EDGAR with its required `User-Agent`.

---

## 1. Create the Worker on Cloudflare
1. Sign in at [dash.cloudflare.com](https://dash.cloudflare.com) → **Workers & Pages** → **Create** → **Create Worker** (e.g., `company-research-proxy`).
2. Replace the default code with:

```js
const ALLOWED_HOSTS = new Set([
  "news.google.com",
  "feeds.finance.yahoo.com",
  "seekingalpha.com",
  "www.economist.com",
  "www.sec.gov",
  "data.sec.gov",
]);

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
  "Access-Control-Allow-Headers": "*",
};

export default {
  async fetch(request) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const reqUrl = new URL(request.url);
    const targetParam = reqUrl.searchParams.get("url");
    if (!targetParam) {
      return new Response("Missing ?url= parameter", { status: 400, headers: CORS_HEADERS });
    }

    let target;
    try {
      target = new URL(targetParam);
    } catch {
      return new Response("Invalid ?url= parameter", { status: 400, headers: CORS_HEADERS });
    }

    if (!ALLOWED_HOSTS.has(target.hostname)) {
      return new Response("Host not allowed", { status: 403, headers: CORS_HEADERS });
    }

    const upstream = await fetch(target.toString(), {
      headers: {
        "User-Agent": "CompanyResearch research@careycarroll.com",
        "Accept": "application/xml, application/rss+xml, application/atom+xml, application/json, */*",
      },
    });

    const headers = new Headers(upstream.headers);
    for (const [k, v] of Object.entries(CORS_HEADERS)) {
      headers.set(k, v);
    }

    return new Response(upstream.body, {
      status: upstream.status,
      headers,
    });
  },
};
```

3. Click **Deploy**, and copy your Worker URL (e.g., `https://company-research-proxy.<your-subdomain>.workers.dev`).

---

## 2. Wire It Into GitHub Pages
Set the repository variable `CORS_PROXY_URL` (which [deploy-pages.yml](../.github/workflows/deploy-pages.yml) already reads) and re-run the Pages deploy:

```zsh
gh variable set CORS_PROXY_URL --body "https://company-research-proxy.<your-subdomain>.workers.dev/?url=" && gh workflow run deploy-pages.yml
```
