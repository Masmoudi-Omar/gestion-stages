import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { environment } from '../environments/environment';
import { jwtInterceptor } from './core/jwt.interceptor';
import { mockBackendInterceptor } from './core/mock/mock-backend.interceptor';
import { routes } from './app.routes';

// En mode mock, l'intercepteur simule le backend (voir environment.useMock).
const intercepteurs = environment.useMock
  ? [jwtInterceptor, mockBackendInterceptor]
  : [jwtInterceptor];

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors(intercepteurs)),
  ],
};
