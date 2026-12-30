// Environnement de production (image Docker servie par nginx).
export const environment = {
  production: true,
  apiUrl: '/api',
  // false : l'application consomme l'API REST reelle, proxifiee par nginx vers backend:8080.
  useMock: false,
};
