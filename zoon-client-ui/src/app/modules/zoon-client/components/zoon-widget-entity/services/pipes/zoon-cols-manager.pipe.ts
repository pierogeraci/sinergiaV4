import { Pipe, PipeTransform } from '@angular/core';

// models
import {ITableConfig} from '../../../../../../models';

@Pipe({
  name: 'zoonColsManager'
})
export class ZoonColsManagerPipe implements PipeTransform {

  transform(cols: ITableConfig, ...args: any[]): any {
    return cols ? Object.values(cols).filter(elem => elem.hidden === '1') : null;
  }
}
