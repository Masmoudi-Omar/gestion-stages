// Environnement de developpement (ng serve).
export const environment = {
  production: false,
  apiUrl: '/api',
  // false : l'application appelle l'API REST reelle via proxy.conf.json (backend sur :8080).
  // Repasser a true pour demontrer l'interface sans backend (mock-backend.interceptor.ts).
  useMock: false,
};
