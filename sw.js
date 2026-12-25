// Simpan kasir di tablet supaya tetap bisa dibuka saat internet putus.
// Selalu ambil versi terbaru langsung dari server (lewati cache browser);
// kalau internet putus, pakai salinan terakhir.
const CACHE = 'kasir-warung-v2'; // nama tetap supaya salinan lama tidak dibuang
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

// Kasir (bukan web pesan/ atau web/) boleh jatuh ke salinan index.html kalau halaman yang diminta belum pernah tersimpan.
const isKasirPage = req => req.mode === 'navigate' && !/\/(pesan|web)\//.test(new URL(req.url).pathname);
const fallback = (req, res) => caches.match(req, { ignoreSearch: req.mode === 'navigate' })
  .then(r => r || (isKasirPage(req) ? caches.match('./index.html') : null))
  .then(r => r || res || Response.error());

self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET' || new URL(req.url).origin !== location.origin) return;
  e.respondWith(
    fetch(req, { cache: 'no-store' })
      .then(res => {
        if (res.ok) {
          const copy = res.clone();
          caches.open(CACHE).then(c => c.put(req, copy));
          return res;
        }
        // Server menolak / bermasalah (404 situs belum ada, 429 kuota habis, 5xx) -> pakai salinan di tablet kalau ada.
        return fallback(req, res);
      })
      .catch(() => fallback(req, null))
  );
});
