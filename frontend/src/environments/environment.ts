// Environnement de developpement (ng serve).
export const environment = {
  production: false,
  apiUrl: '/api',
  // true : reponses simulees par le mock interceptor (developpement sans backend REST).
  // Passer a false pour attaquer le vrai backend Spring Boot via proxy.conf.json.
  useMock: true,
};
