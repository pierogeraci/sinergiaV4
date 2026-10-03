// form config note form
export const NOTE_FORM_CONFIG = [
  {
    name: 'title',
    filters: null,
    labelMultilingual: {
      it: 'Titolo',
      en: 'Title'
    },
    componentType: 'property',
    type: 'string',
    multeplicity: 1,
    order: 1,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'string',
      style: 'col-xs-12 col-sm-12 col-md-12 col-lg-12',
      labelMultilingual: {
        it: 'Titolo',
        en: 'Title'
      },
      placeholderMultilingual: {
        it: 'Titolo',
        en: 'Title'
      },
      validator: 'required'
    },
    entityComponentWidget: {
      type: 'textbox'
    },
    permissions: {
      addable: true,
      removable: true,
      visible: true,
      writable: true
    }
  },
  {
    name: 'description',
    labelMultilingual: {
      it: 'Descrizione',
      en: 'Description'
    },
    componentType: 'property',
    type: 'string',
    multeplicity: 1,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'string',
      style: 'col-xs-12 col-sm-12 col-md-12 col-lg-12',
      labelMultilingual: {
        it: 'Descrizione',
        en: 'Description'
      },
      placeholderMultilingual: {
        it: 'Descrizione',
        en: 'Description'
      },
      validator: null
    },
    entityComponentWidget: {
      type: 'ckeditor'
    },
    permissions: {
      addable: false,
      removable: false,
      visible: true,
      writable: true
    }
  }
];

// form config note form
export const NOTE_SELECT_ITEM_FORM_CONFIG = [
  {
    name: 'item',
    filters: null,
    labelMultilingual: {
      it: 'Ricerca in questa lista',
      en: 'Search in this list'
    },
    componentType: 'property',
    type: 'string',
    multeplicity: 1,
    order: 1,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'string',
      style: 'col-xs-12 col-sm-12 col-md-12 col-lg-12',
      labelMultilingual: {
        it: 'Ricerca in questa lista',
        en: 'Search in this list'
      },
      placeholderMultilingual: {
        it: 'Ricerca in questa lista',
        en: 'Search in this list'
      },
      validator: null
    },
    entityComponentWidget: {
      type: 'autocompleteConfig'
    },
    permissions: {
      addable: true,
      removable: true,
      visible: true,
      writable: true
    }
  }
];
