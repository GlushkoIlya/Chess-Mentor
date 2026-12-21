const CACHE='chess-mentor-web-v3';
const SHELL=['./','./index.html','./manifest.webmanifest','./icon.svg','./engine/stockfish-loader.js'];
self.addEventListener('install',event=>event.waitUntil((async()=>{const cache=await caches.open(CACHE);await cache.addAll(SHELL);await self.skipWaiting()})()));
self.addEventListener('activate',event=>event.waitUntil((async()=>{for(const key of await caches.keys())if(key!==CACHE)await caches.delete(key);await self.clients.claim()})()));
self.addEventListener('fetch',event=>{
  const request=event.request;
  if(request.method!=='GET')return;
  const url=new URL(request.url);
  if(url.origin!==self.location.origin)return;
  if(request.mode==='navigate'||url.pathname.endsWith('/index.html')){
    event.respondWith((async()=>{try{const fresh=await fetch(request);if(fresh.ok){const cache=await caches.open(CACHE);cache.put('./index.html',fresh.clone())}return fresh}catch{return await caches.match('./index.html')||Response.error()}})());
    return;
  }
  event.respondWith((async()=>{const cached=await caches.match(request);if(cached)return cached;try{const fresh=await fetch(request);if(fresh.ok)(await caches.open(CACHE)).put(request,fresh.clone());return fresh}catch{return Response.error()}})());
});
