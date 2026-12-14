// Simpan kasir di tablet supaya tetap bisa dibuka saat internet putus.
// Selalu ambil versi terbaru langsung dari server (lewati cache browser);
// kalau internet putus, pakai salinan terakhir.
const CACHE = 'kasir-warung-v2';
const FILES = ['./', './index.html'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET' || new URL(req.url).origin !== location.origin) return;
  e.respondWith(
    fetch(req, { cache: 'no-store' })
      .then(res => {
        if (res.ok) {
          const copy = res.clone();
          caches.open(CACHE).then(c => c.put(req, copy));
        }
        // server error (GitHub bermasalah) -> pakai salinan di tablet kalau ada
        if (res.status >= 500) return caches.match(req).then(r => r || res);
        return res;
      })
      .catch(() => caches.match(req).then(r => r || caches.match('./index.html')))
  );
});
