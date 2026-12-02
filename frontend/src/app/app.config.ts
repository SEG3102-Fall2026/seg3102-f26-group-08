import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { devActorInterceptor } from './core/auth/dev-actor.interceptor';
import { MapProvider } from './shared/map/map-provider';
import { LeafletMapProvider } from './shared/map/leaflet-map.provider';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding(), withInMemoryScrolling({ scrollPositionRestoration: 'top' })),
    // Person 1: replace devActorInterceptor with the real auth interceptor.
    provideHttpClient(withInterceptors([devActorInterceptor])),
    // Bonus map: the one line to change to use another map provider.
    { provide: MapProvider, useClass: LeafletMapProvider },
  ],
};
