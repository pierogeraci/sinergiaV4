import {enableProdMode} from '@angular/core';
import { platformBrowserDynamic } from '@angular/platform-browser-dynamic';

import { SinergiaModule } from './app/sinergia.module';
 import {environment} from "./environment/environment";
import {ENV} from './environment/environment.token';
export {ENV} from './environment/environment.token';


if (environment.production) {
  enableProdMode();
}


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
