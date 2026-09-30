import { Pipe, PipeTransform } from '@angular/core';
import {IEntityActions} from '../../../../../../models';

/**
 * Filters the actions of the entity header, does not display the actions with jrcRoute search
 */
@Pipe({
  name: 'zoonEntityHeaderActions'
})
export class ZoonEntityHeaderActionsPipe implements PipeTransform {

  transform(list: IEntityActions[], ...args: any[]): any {
    return !!list ? list.filter(elem => !elem.jcrRoute.includes('/search')) : null;
  }
}
