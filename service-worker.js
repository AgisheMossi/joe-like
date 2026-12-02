const CACHE_NAME = "joe-like-offline-v2";
const OFFLINE_PAGE = "/offline.html";

// Installation : mettre la page hors connexion en cache
self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.add(OFFLINE_PAGE))
      .then(() => self.skipWaiting())
  );
});

// Activation : supprimer les anciens caches JOE LIKE
self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter(
            (key) =>
              key.startsWith("joe-like-offline-") &&
              key !== CACHE_NAME
          )
          .map((key) => caches.delete(key))
      )
    ).then(() => self.clients.claim())
  );
});

// Activation immédiate sur demande
self.addEventListener("message", (event) => {
  if (event.data && event.data.type === "SKIP_WAITING") {
    self.skipWaiting();
  }
});

// Navigation : Internet prioritaire, page hors connexion en secours
self.addEventListener("fetch", (event) => {
  if (event.request.mode !== "navigate") return;

  event.respondWith(
    fetch(event.request).catch(async () => {
      const cache = await caches.open(CACHE_NAME);

      const url = new URL(event.request.url);
      const requestedPage = url.pathname.split("/").pop();

      const returnPage =
        requestedPage === "index.html"
          ? "index.html"
          : "download.html";

      const offlineResponse = await cache.match(OFFLINE_PAGE);

      if (offlineResponse) {
        const html = await offlineResponse.text();

        return new Response(
          html.replace(
            "</head>",
            `<script>
              const p = new URLSearchParams(location.search);
              if (!p.has("from")) {
                location.replace("/offline.html?from=${returnPage}");
              }
            </script></head>`
          ),
          {
            headers: {
              "Content-Type": "text/html; charset=utf-8"
            }
          }
        );
      }

      return new Response(
        "Connexion Internet nécessaire pour utiliser JOE LIKE.",
        {
          status: 503,
          headers: {
            "Content-Type": "text/plain; charset=utf-8"
          }
        }
      );
    })
  );
});
