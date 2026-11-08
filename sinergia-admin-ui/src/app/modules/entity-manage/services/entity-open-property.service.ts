import {Injectable} from '@angular/core';
import {HttpEntityService} from './http-entity.service';
import {EntityOpenPropertySelection} from '../models/entity-open-property-selection';

/** La scelta appartiene all'entità, mai alla definizione condivisa della proprietà. */
@Injectable({providedIn: 'root'})
export class EntityOpenPropertyService extends EntityOpenPropertySelection {
  constructor(entities: HttpEntityService) {
    super(entities);
  }
}
