# Mihwar Free AI Weather Brief — Cloudflare Worker

A 100% free scheduled Cloudflare Worker that generates and caches a shared 3-hour Arabic AI Weather Brief (`الطريق الليلة` / `الصقيع والمزروعات` / `ملخص الغد`) for all 12 Libyan cities (`Shahat`, `Al Bayda`, `Susa`, `Derna`, `Al Marj`, `Benghazi`, `Tobruk`, `Misrata`, `Tripoli`, `Sebha`, `Al Kufrah`, `Ghat`).

## Why It Costs \$0
- Runs on Cloudflare Workers Free Tier (`100,000 requests/day`).
- Cron runs once every **3 hours** (`0 */3 * * *`) — only **96 LLM calls/day** total regardless of how many Android users open Mihwar.
- Android phones only `GET /?city=shahat` from Cloudflare KV cache.
- If `LLM_API_KEY` is omitted, it still returns crisp deterministic Arabic briefs.

## 3-Minute Free Deployment
```bash
cd cloudflare-worker
npm install -g wrangler
wrangler login
wrangler kv namespace create MIHWAR_BRIEFS
# Paste the returned KV ID into wrangler.toml
wrangler secret put LLM_API_KEY   # Optional: Free Groq API key (llama-3.1-8b-instant)
wrangler deploy
```

Then paste your Worker URL (e.g. `https://mihwar-ai-brief.<subdomain>.workers.dev`) into **الإعدادات ← مصدر الموجز الذكي** inside the Mihwar Android app.
