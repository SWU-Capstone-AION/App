// 전시장 와이파이가 끊겨도 열리도록 파일을 기기에 보관합니다. 사진은 보관하지 않습니다.
const CACHE = 'aion-booth-1';
const FILES = ['./', 'index.html', 'style.css', 'app.js', 'manifest.webmanifest',
  'assets/pretendard.woff2', 'assets/symbol.png', 'assets/wordmark.png', 'assets/ion.webp', 'assets/icon-192.png', 'assets/icon-512.png',
  ...['blue', 'pink', 'white'].flatMap(n => [`assets/frame-${n}.webp`, `assets/thumb-${n}.webp`])];

self.addEventListener('install', e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting())));
self.addEventListener('activate', e => e.waitUntil(
  caches.keys().then(ks => Promise.all(ks.filter(k => k.startsWith('aion-booth-') && k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())));

// 새 파일을 먼저 확인하고, 3초 안에 응답이 없으면 보관한 파일을 사용
self.addEventListener('fetch', e => {
  const r = e.request;
  if (r.method !== 'GET' || !r.url.startsWith(self.registration.scope)) return;
  e.respondWith((async () => {
    const c = await caches.open(CACHE), old = await c.match(r, { ignoreSearch: true });
    const net = fetch(r).then(res => { if (res.ok) c.put(r, res.clone()); return res; });
    if (!old) return net;
    return Promise.race([net.catch(() => old), new Promise(s => setTimeout(() => s(old), 3000))]);
  })());
});
