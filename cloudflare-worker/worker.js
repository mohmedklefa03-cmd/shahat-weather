/**
 * Mihwar (مِحور) — 100% Free Scheduled AI Weather Brief Worker for Libya
 *
 * Architecture:
 * - Cron runs every 3 hours ("0 *\/3 * * *") and generates a shared Arabic AI Weather Brief
 *   for each Libyan city using Open-Meteo (free) + a free-tier LLM API (Groq / Gemini),
 *   saving the JSON into Cloudflare KV (`MIHWAR_BRIEFS`) with a 3-hour cache TTL.
 * - Android clients ONLY read the cached JSON (`GET /?city=shahat`), so 100,000+ users
 *   cost $0 in LLM calls (zero per-user LLM requests).
 * - If no LLM_API_KEY secret is set, it seamlessly outputs a clean deterministic Arabic brief.
 */

const LIBYAN_CITIES = [
  { id: "shahat", nameAr: "شحات", lat: 32.8278, lon: 21.8622 },
  { id: "al_bayda", nameAr: "البيضاء", lat: 32.7627, lon: 21.7551 },
  { id: "susa", nameAr: "سوسة", lat: 32.8973, lon: 21.9632 },
  { id: "derna", nameAr: "درنة", lat: 32.7648, lon: 22.6367 },
  { id: "al_marj", nameAr: "المرج", lat: 32.4926, lon: 20.8291 },
  { id: "benghazi", nameAr: "بنغازي", lat: 32.1167, lon: 20.0667 },
  { id: "tobruk", nameAr: "طبرق", lat: 32.0836, lon: 23.9764 },
  { id: "misrata", nameAr: "مصراتة", lat: 32.3754, lon: 15.0925 },
  { id: "tripoli", nameAr: "طرابلس", lat: 32.8872, lon: 13.1913 },
  { id: "sebha", nameAr: "سبها", lat: 27.0377, lon: 14.4283 },
  { id: "al_kufrah", nameAr: "الكفرة", lat: 24.1989, lon: 23.2909 },
  { id: "ghat", nameAr: "غات", lat: 24.9633, lon: 10.1800 },
];

export default {
  /** HTTP endpoint consumed by Mihwar Android app: GET /?city=shahat */
  async fetch(request, env) {
    const url = new URL(request.url);
    const cityId = (url.searchParams.get("city") || "shahat").toLowerCase();
    const city = LIBYAN_CITIES.find((c) => c.id === cityId) || LIBYAN_CITIES[0];

    const cacheKey = `brief:${city.id}`;
    if (env.MIHWAR_BRIEFS) {
      const cached = await env.MIHWAR_BRIEFS.get(cacheKey);
      if (cached) {
        return new Response(cached, {
          headers: {
            "content-type": "application/json; charset=utf-8",
            "cache-control": "public, max-age=1800",
            "access-control-allow-origin": "*",
          },
        });
      }
    }

    // Cache miss (e.g., first deployment before cron runs): generate once and store for 3 hours
    const payload = await generateCityBrief(city, env);
    const serialized = JSON.stringify(payload);
    if (env.MIHWAR_BRIEFS) {
      await env.MIHWAR_BRIEFS.put(cacheKey, serialized, { expirationTtl: 11400 });
    }
    return new Response(serialized, {
      headers: {
        "content-type": "application/json; charset=utf-8",
        "cache-control": "public, max-age=1800",
        "access-control-allow-origin": "*",
      },
    });
  },

  /** Cloudflare Cron Trigger (every 3 hours) pre-warms all 12 Libyan cities */
  async scheduled(_event, env, ctx) {
    ctx.waitUntil(
      (async () => {
        for (const city of LIBYAN_CITIES) {
          try {
            const payload = await generateCityBrief(city, env);
            if (env.MIHWAR_BRIEFS) {
              await env.MIHWAR_BRIEFS.put(`brief:${city.id}`, JSON.stringify(payload), {
                expirationTtl: 11400,
              });
            }
          } catch (err) {
            console.error(`Failed brief for ${city.id}:`, err);
          }
        }
      })()
    );
  },
};

async function fetchOpenMeteoSummary(city) {
  const model = city.lat >= 30 ? "icon_eu" : "icon_global";
  const forecastUrl =
    `https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}` +
    `&timezone=Africa%2FTripoli&forecast_days=2&models=${model}` +
    `&hourly=temperature_2m,apparent_temperature,precipitation_probability,rain,snowfall,wind_gusts_10m,visibility`;

  const aqUrl =
    `https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${city.lat}&longitude=${city.lon}` +
    `&timezone=Africa%2FTripoli&forecast_days=1&hourly=dust,aerosol_optical_depth`;

  const [fRes, aqRes] = await Promise.all([fetch(forecastUrl), fetch(aqUrl)]);
  const fJson = await fRes.json();
  const aqJson = aqRes.ok ? await aqRes.json() : {};

  const h = fJson.hourly || {};
  const temps = (h.temperature_2m || []).slice(0, 24).filter((v) => typeof v === "number");
  const gusts = (h.wind_gusts_10m || []).slice(0, 24).filter((v) => typeof v === "number");
  const rain = (h.rain || []).slice(0, 24).reduce((a, b) => a + (b || 0), 0);
  const snow = (h.snowfall || []).slice(0, 24).reduce((a, b) => a + (b || 0), 0);
  const minVisKm = Math.min(...(h.visibility || [15000]).slice(0, 24).map((v) => (v || 15000) / 1000));
  const maxDust = Math.max(...((aqJson.hourly && aqJson.hourly.dust) || [20]).slice(0, 24));

  return {
    nowTempC: Math.round(temps[0] ?? 15),
    minTempC: Math.round(Math.min(...(temps.length ? temps : [10]))),
    maxTempC: Math.round(Math.max(...(temps.length ? temps : [18]))),
    maxGustKmh: Math.round(Math.max(...(gusts.length ? gusts : [20]))),
    rain24hMm: Number(rain.toFixed(1)),
    snow24hCm: Number(snow.toFixed(1)),
    minVisKm: Number(minVisKm.toFixed(1)),
    maxDustUgM3: Math.round(maxDust),
  };
}

async function generateCityBrief(city, env) {
  const m = await fetchOpenMeteoSummary(city);
  let briefs = deterministicArabicBriefs(city, m);

  // Optional free-tier LLM enhancement (Groq Llama 3.1 / OpenAI-compatible free tier)
  if (env.LLM_API_KEY) {
    try {
      const llmEndpoint = env.LLM_API_URL || "https://api.groq.com/openai/v1/chat/completions";
      const llmModel = env.LLM_MODEL || "llama-3.1-8b-instant";
      const prompt =
        `أنت خبير طقس لمدينة ${city.nameAr} في ليبيا. البيانات القادمة (24 ساعة): ` +
        `الحرارة الآن ${m.nowTempC}°C (الصغرى ${m.minTempC}°، العظمى ${m.maxTempC}°)، مطر ${m.rain24hMm} مم، ` +
        `ثلج ${m.snow24hCm} سم، أقصى هبّة ${m.maxGustKmh} كم/س، أدنى رؤية ${m.minVisKm} كم، غبار CAMS ${m.maxDustUgM3} µg/m³. ` +
        `أعد JSON فقط بهذه المفاتيح الثلاثة بدون أي نص إضافي:\n` +
        `{"ROAD_TONIGHT":{"line1":"...","line2":"..."},"FROST_CROPS":{"line1":"...","line2":"..."},"TOMORROW_OUTLOOK":{"line1":"...","line2":"..."}}` +
        `\nكل سطر جملة عربية عملية ومختصرة جداً (أقل من 18 كلمة) تركز على ماذا يفعل المستخدم ومتى.`;

      const resp = await fetch(llmEndpoint, {
        method: "POST",
        headers: {
          "content-type": "application/json",
          authorization: `Bearer ${env.LLM_API_KEY}`,
        },
        body: JSON.stringify({
          model: llmModel,
          temperature: 0.3,
          response_format: { type: "json_object" },
          messages: [{ role: "user", content: prompt }],
        }),
      });

      if (resp.ok) {
        const data = await resp.json();
        const content = data?.choices?.[0]?.message?.content;
        if (content) {
          const parsed = JSON.parse(content);
          if (parsed?.ROAD_TONIGHT?.line1 && parsed?.FROST_CROPS?.line1 && parsed?.TOMORROW_OUTLOOK?.line1) {
            briefs = parsed;
          }
        }
      }
    } catch (err) {
      console.warn("LLM fallback triggered:", err);
    }
  }

  return {
    cityId: city.id,
    cityAr: city.nameAr,
    generatedAt: new Date().toISOString(),
    metrics: m,
    briefs,
  };
}

function deterministicArabicBriefs(city, m) {
  const roadLine1 =
    m.snow24hCm >= 0.3 || m.minTempC <= 1
      ? `توخَّ الحذر على طرق ${city.nameAr} الليلة؛ هبوط الحرارة إلى ${m.minTempC}° يرفع خطر الانجماد.`
      : m.rain24hMm >= 10
      ? `أمطار غزيرة (${m.rain24hMm} مم) في ${city.nameAr}؛ تجنّب مجاري الأودية والمنحدرات المبتلة.`
      : m.minVisKm < 1.5
      ? `ضباب متوقع يخفض الرؤية إلى ${m.minVisKm} كم حول ${city.nameAr}؛ استخدم مصابيح الضباب.`
      : `الطرق في ${city.nameAr} سالكة ومستقرة الليلة برؤية جيدة وحرارة حول ${m.nowTempC}°.`;

  const roadLine2 =
    m.maxGustKmh >= 55
      ? `هبّات رياح نشطة تصل ${m.maxGustKmh} كم/س — خفّض السرعة على الطرق المكشوفة.`
      : m.maxDustUgM3 >= 220
      ? `غبار صحراوي مرتفع (${m.maxDustUgM3} µg/m³) — أغلق نوافذ السيارة وارتدِ الكمامة عند الحاجة.`
      : `لا عوائق جوية خطيرة متوقعة خلال الساعات القادمة.`;

  const frostLine1 =
    m.minTempC <= 2
      ? `خطر صقيع حقيقي الليلة (${m.minTempC}°)؛ غطِّ الشتلات والبيوت المحمية قبل المساء.`
      : `لا خطر صقيع متوقع في ${city.nameAr} مع صغرى حول ${m.minTempC}°.`;

  const frostLine2 =
    m.maxGustKmh >= 50
      ? `ثبّت أغطية البيوت البلاستيكية جيداً بسبب هبّات الرياح (${m.maxGustKmh} كم/س).`
      : `الأجواء مناسبة للأعمال الزراعية المعتادة والري الصباحي.`;

  return {
    ROAD_TONIGHT: { line1: roadLine1, line2: roadLine2 },
    FROST_CROPS: { line1: frostLine1, line2: frostLine2 },
    TOMORROW_OUTLOOK: {
      line1: `تتراوح الحرارة خلال 24 ساعة في ${city.nameAr} بين ${m.minTempC}° و${m.maxTempC}°.`,
      line2:
        m.rain24hMm >= 5
          ? `فرص الهطول مستمرة بإجمالي ${m.rain24hMm} مم مع متابعة تحديثات النماذج الثلاثة.`
          : `أجواء مستقرة عموماً ومناسبة للأنشطة الخارجية والتنقل بين المدن.`,
    },
  };
}
