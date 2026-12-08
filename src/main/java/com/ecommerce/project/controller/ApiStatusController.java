package com.ecommerce.project.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small public landing/status page for the API host.
 *
 * <p>Without this, opening the bare API URL in a browser fell through to
 * {@code anyRequest().authenticated()} and showed a confusing 401 JSON body.
 * The API root now answers with a human-readable page (and /health with JSON),
 * while the storefront itself lives on Netlify.</p>
 */
@RestController
public class ApiStatusController {

    @Value("${app.public.storefront-url:https://rangva-store.netlify.app}")
    private String storefrontUrl;

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> index() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.TEXT_HTML)
                .body(PAGE.replace("STOREFRONT_URL", storefrontUrl));
    }

    /** Lightweight, database-free liveness probe. */
    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "rangva-api");
        body.put("time", Instant.now().toString());
        body.put("storefront", storefrontUrl);
        return body;
    }

    private static final String PAGE = """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Rangva API — Live</title>
<style>
:root{color-scheme:dark}
*{box-sizing:border-box}
body{margin:0;font-family:ui-sans-serif,system-ui,-apple-system,"Segoe UI",sans-serif;background:#141210;color:#F3E9DC;min-height:100vh;display:grid;place-items:center;padding:24px}
.card{width:100%;max-width:560px;background:#1C1A17;border:1px solid #322D28;border-radius:16px;padding:32px}
.brand{font-family:Georgia,serif;letter-spacing:.18em;font-size:26px;font-weight:700}
.brand span{color:#C05B45}
.tag{color:#9C9288;font-size:13px;margin-top:6px}
.status{display:flex;align-items:center;gap:10px;margin:24px 0 8px;font-size:14px}
.dot{width:10px;height:10px;border-radius:50%;background:#3fbf6f;box-shadow:0 0 0 4px rgba(63,191,111,.15);transition:background .2s}
.dot.bad{background:#d9534f;box-shadow:0 0 0 4px rgba(217,83,79,.15)}
.mono{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:12px;color:#9C9288;min-height:16px}
.links{display:grid;gap:10px;margin-top:22px}
a.btn{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:13px 16px;border:1px solid #322D28;border-radius:10px;color:#F3E9DC;text-decoration:none;font-size:14px;background:#211E1A}
a.btn:hover{border-color:#C05B45;background:#262220}
a.btn small{color:#9C9288;font-weight:400}
.gw{display:flex;gap:8px;flex-wrap:wrap;margin-top:18px}
.pill{font-size:11px;padding:5px 10px;border-radius:999px;border:1px solid #322D28;color:#9C9288}
.pill.on{color:#8fe3b0;border-color:#2f5f43}
.note{margin-top:22px;padding-top:16px;border-top:1px solid #2A2621;color:#8b8178;font-size:12px;line-height:1.7}
</style>
</head>
<body>
<main class="card">
  <div class="brand">RANG<span>VA</span></div>
  <div class="tag">API server — Rangva store backend</div>

  <div class="status"><span id="dot" class="dot"></span><strong id="state">Checking…</strong></div>
  <div class="mono" id="meta">&nbsp;</div>

  <div class="links">
    <a class="btn" href="STOREFRONT_URL" target="_blank" rel="noreferrer"><span>Open storefront</span><small>rangva-store.netlify.app</small></a>
    <a class="btn" href="/api/public/products?pageSize=4" target="_blank" rel="noreferrer"><span>Products API</span><small>JSON</small></a>
    <a class="btn" href="/swagger-ui/index.html" target="_blank" rel="noreferrer"><span>API docs</span><small>Swagger UI</small></a>
  </div>

  <div class="gw" id="gateways"></div>

  <div class="note">
    Ye address API hai, is liye yahan JSON/HTML status milta hai — shopping site
    alag domain par chalti hai. Status har 30 second me khud refresh hota hai.
  </div>
</main>
<script>
async function refresh() {
  const dot = document.getElementById('dot');
  const state = document.getElementById('state');
  const meta = document.getElementById('meta');
  const gw = document.getElementById('gateways');
  try {
    const [health, methods] = await Promise.all([
      fetch('/health', { cache: 'no-store' }).then(r => r.json()),
      fetch('/api/public/payments/methods', { cache: 'no-store' }).then(r => r.json()),
    ]);
    dot.classList.remove('bad');
    state.textContent = 'API online';
    meta.textContent = 'checked ' + new Date().toLocaleTimeString() + ' · ' + health.service;
    const labels = [['jazzcash','JazzCash'],['easypaisa','Easypaisa'],['safepay','Safepay'],['testMode','Test mode']];
    gw.innerHTML = labels.map(([key, label]) =>
      '<span class="pill ' + (methods[key] ? 'on' : '') + '">' + label + ': ' +
      (methods[key] ? 'on' : 'off') + '</span>').join('');
  } catch (error) {
    dot.classList.add('bad');
    state.textContent = 'API unreachable';
    meta.textContent = String(error);
  }
}
refresh();
setInterval(refresh, 30000);
</script>
</body>
</html>
""";
}
