import {enableProdMode, InjectionToken} from '@angular/core';
import { platformBrowserDynamic } from '@angular/platform-browser-dynamic';

import { SinergiaModule } from './app/sinergia.module';
 import {environment} from "./environment/environment";


if (environment.production) {
  enableProdMode();
}


// Injection token for environment variables
export const ENV = new InjectionToken<any>('env');

const bootstrap = (body) => {
  return platformBrowserDynamic([
    {provide: ENV, useValue: { ...environment, ...body}}
  ])
      .bootstrapModule(SinergiaModule)
      .catch(err => console.error(err));
}

// Load environment.json first; fallback to environment.ts
fetch('assets/environment/environment.json')
    .then(res => res.json())
    .then(body => bootstrap(body))
    .catch(() => bootstrap(undefined));
