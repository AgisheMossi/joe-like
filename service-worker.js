
const CACHE_NAME = "joe-like-offline-v1";
const OFFLINE_PAGE = "/offline.html";

// Installation : conserver uniquement la page de secours
self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.add(OFFLINE_PAGE))
      .then(() => self.skipWaiting())
  );
});

// Activation
self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => key.startsWith("joe-like-offline-") && key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      )
    ).then(() => self.clients.claim())
  );
});

// Mise à jour immédiate sur demande
self.addEventListener("message", (event) => {
  if (event.data && event.data.type === "SKIP_WAITING") {
    self.skipWaiting();
  }
});

// Navigation : Internet prioritaire
self.addEventListener("fetch", (event) => {
  if (event.request.mode !== "navigate") return;

  event.respondWith(
    fetch(event.request).catch(async () => {
      const cache = await caches.open(CACHE_NAME);
      return await cache.match(OFFLINE_PAGE) ||
        new Response(
          "Connexion Internet nécessaire pour utiliser JOE LIKE.",
          { headers: { "Content-Type": "text/plain; charset=utf-8" } }
        );
    })
  );
});
