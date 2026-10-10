import {InjectionToken} from '@angular/core';

// Shared by services and bootstrap without importing the executable entrypoint.
export const ENV = new InjectionToken<any>('env');
