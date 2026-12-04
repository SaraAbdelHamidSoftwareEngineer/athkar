const V = 'athkar-v4';
const SHELL = ['./', 'index.html', 'manifest.webmanifest', 'icons/icon-192.png', 'icons/icon-512.png', 'icons/apple-touch-icon.png', 'home/evening.jpg', 'home/morning.jpg', 'home/sleep.jpg', 'home/tasbeeh.jpg', 'home/duas.jpg', 'home/after.jpg', 'home/banner.jpg', 'home/n_mosque.png', 'home/n_tasbeeh.png', 'home/n_quran.png', 'home/n_counter.png', 'home/n_settings.png'];
const AUDIO = ['audio/madina1.mp3', 'audio/madina2.mp3', 'audio/madina-fajr.mp3', 'audio/makkah.mp3', 'audio/makkah-fajr.mp3',
  'audio/abdulbasit.mp3', 'audio/abdulbasit-fajr.mp3', 'audio/hussary.mp3', 'audio/mishary.mp3'];

self.addEventListener('install', e => {
  e.waitUntil((async () => {
    const c = await caches.open(V);
    await c.addAll(SHELL);
    await Promise.allSettled(AUDIO.map(u => c.add(u)));
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', e => {
  e.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(keys.filter(k => k !== V).map(k => caches.delete(k)));
    await self.clients.claim();
  })());
});

async function rangeResponse(req) {
  const c = await caches.open(V);
  const r = await c.match(req.url, { ignoreSearch: true });
  if (!r) return fetch(req);
  const buf = await r.arrayBuffer();
  const m = /bytes=(\d*)-(\d*)/.exec(req.headers.get('range') || '');
  const s = m && m[1] ? +m[1] : 0;
  let e = m && m[2] ? +m[2] : buf.byteLength - 1;
  e = Math.min(e, buf.byteLength - 1);
  return new Response(buf.slice(s, e + 1), {
    status: 206,
    headers: {
      'Content-Type': r.headers.get('Content-Type') || 'audio/mpeg',
      'Content-Range': `bytes ${s}-${e}/${buf.byteLength}`,
      'Content-Length': String(e - s + 1)
    }
  });
}

self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin === location.origin) {
    if (req.headers.has('range')) { e.respondWith(rangeResponse(req)); return; }
    if (req.mode === 'navigate') {
      e.respondWith(fetch(req).then(r => {
        const copy = r.clone(); caches.open(V).then(c => c.put('index.html', copy)); return r;
      }).catch(() => caches.match('index.html')));
      return;
    }
    e.respondWith(caches.match(req, { ignoreSearch: true }).then(hit => hit || fetch(req).then(r => {
      if (r.ok) { const copy = r.clone(); caches.open(V).then(c => c.put(req, copy)); }
      return r;
    })));
    return;
  }
  if (url.hostname === 'fonts.googleapis.com' || url.hostname === 'fonts.gstatic.com') {
    e.respondWith(caches.open(V).then(async c => {
      const hit = await c.match(req);
      const net = fetch(req).then(r => { c.put(req, r.clone()); return r; }).catch(() => hit);
      return hit || net;
    }));
  }
});

self.addEventListener('notificationclick', e => {
  e.notification.close();
  e.waitUntil((async () => {
    const all = await clients.matchAll({ type: 'window', includeUncontrolled: true });
    for (const c of all) { if ('focus' in c) return c.focus(); }
    return clients.openWindow('./index.html');
  })());
});
