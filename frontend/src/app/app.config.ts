import {ApplicationConfig, provideBrowserGlobalErrorListeners, provideAppInitializer, inject} from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { credentialsInterceptor } from './core/auth/dev-actor.interceptor';
import { MapProvider } from './shared/map/map-provider';
import { LeafletMapProvider } from './shared/map/leaflet-map.provider';
import { SessionService } from './core/auth/session.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideAppInitializer(() => inject(SessionService).restoreSession()),
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding(), withInMemoryScrolling({ scrollPositionRestoration: 'top' })),
    provideHttpClient(withInterceptors([credentialsInterceptor])),
    // Bonus map: the one line to change to use another map provider.
    { provide: MapProvider, useClass: LeafletMapProvider },
  ],
};
