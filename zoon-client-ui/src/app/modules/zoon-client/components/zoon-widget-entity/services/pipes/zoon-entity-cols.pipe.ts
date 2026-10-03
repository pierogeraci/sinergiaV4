import { Pipe, PipeTransform } from '@angular/core';

// view col in the entity table
@Pipe({
  name: 'sinergiaEntityCols'
})
export class SinergiaEntityColsPipe implements PipeTransform {

  transform(cols: any, ...args: any[]): any {
    return cols.filter(elem => elem.viewed);
  }
}
