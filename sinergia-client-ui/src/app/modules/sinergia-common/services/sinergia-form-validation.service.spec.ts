import '../../../sinergia.module';
import { SinergiaFormValidationService } from './sinergia-form-validation.service';
import {SinergiaWidgetItemComponent} from '../../sinergia-client/components/sinergia-widget-item/sinergia-widget-item.component';

describe('SinergiaFormValidationService', () => {
  let service: SinergiaFormValidationService;

  beforeEach(() => {
    service = new SinergiaFormValidationService({} as any);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  const config: any = {
    contactDetails: {
      entityComponentWidget: {type: 'structure'},
      entityComponentRelated: [
        {name: 'email', entityComponentWidget: {type: 'textbox'}},
        {name: 'primary', entityComponentWidget: {type: 'checkbox'}}
      ]
    },
    contacts: {entityComponentWidget: {type: 'structure'}, entityComponentRelated: []}
  };

  for (const empty of [null, undefined, []]) {
    it(`accepts an empty structured group (${JSON.stringify(empty)})`, () => {
      const data = {contactDetails: empty, contacts: null};
      service.processPayloadData(config, data);
      expect(data.contactDetails).toEqual([]);
      expect(data.contacts).toEqual([]);
    });
  }

  it('preserves and normalizes multiple rows while another group is null', () => {
    const data: any = {contactDetails: [
      {email: 'one@example.test', primary: true},
      {email: '', primary: false}
    ], contacts: null};
    service.processPayloadData(config, data);
    expect(data.contactDetails).toEqual([
      {email: 'one@example.test', primary: '1'},
      {email: null, primary: '0'}
    ]);
    expect(data.contacts).toEqual([]);
  });

  for (const invalid of [{email: 'one@example.test'}, 'text', 42, [null], ['text']]) {
    it(`rejects malformed structured data (${JSON.stringify(invalid)})`, () => {
      let message = '';
      try {
        service.processPayloadData(config, {contactDetails: invalid});
      } catch (error) {
        message = (error as Error).message;
      }
      expect(message).toContain('campo strutturato "contactDetails"');
    });
  }

  it('skips fields without a widget', () => {
    const data = {title: 'unchanged'};
    service.processPayloadData({title: {entityComponentWidget: null}} as any, data);
    expect(data.title).toBe('unchanged');
  });

  it('stops the spinner and keeps editable data when payload preparation fails', async () => {
    const component: any = Object.create(SinergiaWidgetItemComponent.prototype);
    const current = {data: {title: 'original', contactDetails: 'invalid'}};
    component.item = {details: current, config: {}};
    component.sinergiaForm = {valid: true};
    component.importedCode = {};
    component.actionSelect = {writeValue: jasmine.createSpy('resetAction')};
    component._zFormCollectionSrv = {getConfig: () => config};
    component._zStoreSrv = {getItemStore: () => current};
    component._zUtilitiesSrv = {viewSnackBar: jasmine.createSpy('viewSnackBar')};
    component._zItemHttpSrv = {getItemsAction: jasmine.createSpy('getItemsAction')};
    component._zFormValidationSrv = {
      setFormAsValid: () => {},
      checkReqFormFieldValidity: () => ({result: true}),
      checkFormValidity: () => {},
      processPayloadData: (_properties, data) => {
        data.title = 'partial normalization';
        throw new Error('invalid structured field');
      }
    };
    await component.executeAction({
      name: 'acSave', system: false, required: [], labelMultilingual: {it: 'Salva', en: 'Save'}
    });
    expect(component.isLoading).toBeFalse();
    expect(component.actionSelect.writeValue).toHaveBeenCalledWith(undefined);
    expect(component._zUtilitiesSrv.viewSnackBar).toHaveBeenCalled();
    expect(component._zItemHttpSrv.getItemsAction).not.toHaveBeenCalled();
    expect(current.data.title).toBe('original');
  });
});
