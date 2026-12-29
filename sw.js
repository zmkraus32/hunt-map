/* Keeps the last good copy of the page so the map opens in a browser with no signal. */
const NAME = 'hunt-page';
self.addEventListener('install', e => e.waitUntil(caches.open(NAME).then(c => c.add('./')).then(() => self.skipWaiting())));
self.addEventListener('activate', e => e.waitUntil(self.clients.claim()));
self.addEventListener('fetch', e => {
  if (e.request.mode !== 'navigate' || !/\/(index\.html)?$/.test(new URL(e.request.url).pathname)) return;
  e.respondWith((async () => {
    const cache = await caches.open(NAME), saved = await cache.match('./');
    const fresh = fetch(e.request).then(r => { if (r.ok) cache.put('./', r.clone()); return r; });
    if (!saved) return fresh;
    fresh.catch(() => {});
    return Promise.race([fresh, new Promise((_, no) => setTimeout(no, 4000))]).catch(() => saved);
  })());
});
