## step 1     - onLogin -> mock: profile.json
    {
      idUserProfile: "1fc5d04e-2016-4b22-bd4e-05c279e66dd4"
      name: "Antonio"
      surname: "Neri"
      email: "a.neri@mail.it"
      profileImage: string
    }

## step 2    - onOpenDialogProfile (Elenco dei profili) -> mock: profiles.json
#### alla selezione del profilo si ricarica zoon-client.component
    [
      {
        id: "fd818da6-7897-4fd2-b2fe-8cb0b33de106"
        name: "Fornitore",
      },
      {
        id: "1fc5d04e-2016-4b22-bd4e-05c279e66dd4"
        name: "Ufficio Acquisti",
      }
    ]

## Notification record example
    {
      "id": "cef33f67-8fba-43bd-bb38-ab03ba6604c4",
      "type": "rating",
      "readed": true,
      "itemId": "aeee7cab-0ff4-4df2-9bda-7af24f89b09b",
      "title": "Titolo per fornitura 4",
      "date": "2020-05-08T12:17:32.542Z",
      "message": "Sei stato assegnato a quest'item",
      "sender": {
        "avatar": "avatar1.jpg",
        "name": "Antonio",
        "surname": "Neri"
      }
    }


## on load zoon-client  (configurazione delle entità) -> mock: entities.json
    [
        entityData: {
            name: '',               // nome del entity (univoco)
            zoonType: '',           // ignore
            useFilter: '',          // ignore
            hiddenFilter: '',       // visualizza filter button
            openFilter: '',         // aperto di default o no
            showColumnFavorite: '',           // visualizza o no la colonna 
            showColumnEntityJcrName: '',           // visualizza o no la colonna 
            showColumnMultipleSelection: '',  // commonaction c'è o meno
            showColumnAction: '',  // commonaction c'è o meno
            entityComponentList: [], // details
                entityComponentTableConfig: [
                    {
                        fixedPosition: null           // sticky 
                        hidden: "1"                   // puo essere nascosta o meno, equivalente a 'persistent'
                        visible: "1"                  // visibile o meno, equivalente a 'viewed'
                        id: 157
                        name: "workflowName"
                        labelMultilingual: {it: "Nome Workflow", en: "Workflow name"}
                        order: 1603
                        sortable: "1"
                        style: "width: 150px"
                        type: "string"
                    }
                ],
                entityComponentFormConfig: [
                ],
                ...                
            entityFieldsetList: [], // sections
        },
        entityActions: [            // actions nella header
            
        ]
    ]
    
    
    
    [
        {
          "id": "fe",
          "path": "front-end",
          "label": "FrontEnd",
          "title": "FrontEnd",
          "subtitle": "The best",
          "icon": "insert_drive_file",
          "color": "#008b8b",
          "actions": [
            {
              "id": "acCreaSelezione",
              "label": "Nuovo",
              "icon": null,
              "color": null
            }
          ],
          "filter": {
            "hidden": true,
            "expanded": true,
            "filters": ["da rivedere la struttura del singono filtro: dovro ancora lavorare con xpath?"]
          },
          "details": {
            "properties": [
              {
                "key": "keyCheckbox",
                "table": {
                  "type": "checkbox",
                  "label": null,
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": null
              },
              {
                "key": "privacy",
                "table": null,
                "form": {
                  "type": "checkbox",
                  "addition": null,
                  "label": "Privacy",
                  "placeholder": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6",
                  "validators": null
                }
              },
              {
                "key": "title",
                "table": {
                  "type": "link",
                  "label": "Titolo",
                  "sortable": true,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Ragione Sociale",
                  "placeholder": "Ragione Sociale",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "email",
                "table": {
                  "type": "link",
                  "label": "Email",
                  "sortable": true,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Email",
                  "placeholder": "Email",
                  "validators": ["email"],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "subtitle",
                "table": {
                  "type": "text",
                  "label": "Sottotitolo",
                  "sortable": false,
                  "persistent": false,
                  "sticky": null,
                  "viewed": false,
                  "style": "min-width: 200px;"
                },
                "form": null
              },
              {
                "key": "dataacc",
                "table": {
                  "type": "datetime",
                  "label": "Data di Accettazione",
                  "sortable": true,
                  "persistent": false,
                  "sticky": null,
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "datetime",
                  "addition": null,
                  "label": "Data di Accettazione",
                  "placeholder": "Data di Accettazione",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "ragsoc",
                "table": {
                  "type": "text",
                  "label": "Ragione sociale",
                  "sortable": false,
                  "persistent": false,
                  "sticky": null,
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Ragione Sociale",
                  "placeholder": "Ragione Sociale",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "formag",
                "table": null,
                "form": {
                  "type": "select",
                  "addition": {
                    "parameter": "vedere meglio i parametri per getComboBox (per popolare la select)"
                  },
                  "label": "Forma Giuridica",
                  "placeholder": "Forma Giuridica",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "maincat",
                "table": {
                  "type": "text",
                  "label": "Categorie Principali",
                  "sortable": false,
                  "persistent": false,
                  "sticky": null,
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "autocomplete",
                  "addition": {
                    "entity": "categoria",
                    "property": "title",
                    "formControlName": "lookupMaincat"
                  },
                  "label": "Categorie Principali",
                  "placeholder": "Categorie Principali",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              }
            ],
            "sections": [
              {
                "title": "Sezione Azienda",
                "fields": ["dataacc", "ragsoc", "formag"]
              },
              {
                "title": "Sezione Azienda",
                "fields": ["dataacc", "ragsoc", "formag"]
              }
            ],
            "asset": [
              {
                "key": "key",
                "table": {
                  "label": null,
                  "type": "checkbox",
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": null
              },
              {
                "key": "desc",
                "table": null,
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Descrizione",
                  "placeholder": "Descrizione",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "datadiscadenza",
                "table": null,
                "form": {
                  "type": "datetime",
                  "addition": null,
                  "label": "Data scadenza",
                  "placeholder": "Data scadenza",
                  "validators": [
                    "minSysdate"
                  ],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "desc",
                "table": null,
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Descrizione",
                  "placeholder": "Descrizione",
                  "validators": [
                    "required"
                  ],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "expiration_date",
                "table": {
                  "label": "Data Scadenza",
                  "type": "datetime",
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "datetime",
                  "addition": null,
                  "label": "Data scadenza",
                  "placeholder": "Data scadenza",
                  "validators": [
                    "minSysdate"
                  ],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "note",
                "table": null,
                "form": {
                  "type": "textarea",
                  "addition": null,
                  "label": "Note",
                  "placeholder": "Note",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "actions",
                "table": {
                  "label": "actions",
                  "type": "icon",
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": null
              }
            ]
          }
        },
        {
          "id": "fe",
          "path": "back-end",
          "label": "BackEnd",
          "title": "BackEnd",
          "subtitle": "Without FE they don't exist",
          "icon": "insert_drive_file",
          "color": "#008b8b",
          "actions": [
            {
              "id": "acCreaSelezione",
              "label": "Nuovo",
              "icon": null,
              "color": null
            }
          ],
          "filter": {
            "hidden": true,
            "expanded": true,
            "filters": ["da rivedere la struttura del singono filtro: dovro ancora lavorare con xpath?"]
          },
          "details": {
            "properties": [
              {
                "key": "keyCheckbox",
                "table": {
                  "type": "checkbox",
                  "label": null,
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": null
              },
              {
                "key": "privacy",
                "table": null,
                "form": {
                  "type": "checkbox",
                  "addition": null,
                  "label": "Privacy",
                  "placeholder": null,
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "title",
                "table": {
                  "type": "link",
                  "label": "Titolo",
                  "sortable": true,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Ragione Sociale",
                  "placeholder": "Ragione Sociale",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "email",
                "table": {
                  "type": "link",
                  "label": "Email",
                  "sortable": true,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Email",
                  "placeholder": "Email",
                  "validators": ["email"],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "subtitle",
                "table": {
                  "type": "text",
                  "label": "Sottotitolo",
                  "sortable": false,
                  "persistent": false,
                  "sticky": null,
                  "viewed": false,
                  "style": "min-width: 200px;"
                },
                "form": null
              },
              {
                "key": "dataacc",
                "table": {
                  "type": "datetime",
                  "label": "Data di Accettazione",
                  "sortable": true,
                  "persistent": false,
                  "sticky": null,
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "datetime",
                  "addition": null,
                  "label": "Data di Accettazione",
                  "placeholder": "Data di Accettazione",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "ragsoc",
                "table": {
                  "type": "text",
                  "label": "Ragione sociale",
                  "sortable": false,
                  "persistent": false,
                  "sticky": null,
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Ragione Sociale",
                  "placeholder": "Ragione Sociale",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "formag",
                "table": null,
                "form": {
                  "type": "select",
                  "addition": {
                    "parameter": "vedere meglio i parametri per getComboBox (per popolare la select)"
                  },
                  "label": "Forma Giuridica",
                  "placeholder": "Forma Giuridica",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "maincat",
                "table": {
                  "type": "text",
                  "label": "Categorie Principali",
                  "sortable": false,
                  "persistent": false,
                  "sticky": null,
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "autocomplete",
                  "addition": {
                    "entity": "categoria",
                    "property": "title",
                    "formControlName": "lookupMaincat"
                  },
                  "label": "Categorie Principali",
                  "placeholder": "Categorie Principali",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              }
            ],
            "sections": [
              {
                "title": "Sezione Azienda",
                "fields": ["dataacc", "ragsoc", "formag"]
              },
              {
                "title": "Sezione Azienda",
                "fields": ["dataacc", "ragsoc", "formag"]
              }
            ],
            "asset": [
              {
                "key": "key",
                "table": {
                  "label": null,
                  "type": "checkbox",
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": null
              },
              {
                "key": "desc",
                "table": null,
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Descrizione",
                  "placeholder": "Descrizione",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "datadiscadenza",
                "table": null,
                "form": {
                  "type": "datetime",
                  "addition": null,
                  "label": "Data scadenza",
                  "placeholder": "Data scadenza",
                  "validators": [
                    "minSysdate"
                  ],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "desc",
                "table": null,
                "form": {
                  "type": "input",
                  "addition": null,
                  "label": "Descrizione",
                  "placeholder": "Descrizione",
                  "validators": [
                    "required"
                  ],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "expiration_date",
                "table": {
                  "label": "Data Scadenza",
                  "type": "datetime",
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": {
                  "type": "datetime",
                  "addition": null,
                  "label": "Data scadenza",
                  "placeholder": "Data scadenza",
                  "validators": [
                    "minSysdate"
                  ],
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "note",
                "table": null,
                "form": {
                  "type": "textarea",
                  "addition": null,
                  "label": "Note",
                  "placeholder": "Note",
                  "validators": null,
                  "class": "col-xs-12 col-sm-12 col-md-6 col-lg-6"
                }
              },
              {
                "key": "actions",
                "table": {
                  "label": "actions",
                  "type": "icon",
                  "sortable": false,
                  "persistent": true,
                  "sticky": "start",
                  "viewed": true,
                  "style": "min-width: 200px;"
                },
                "form": null
              }
            ]
          }
        }
      ]

## Filters
    {
        ...
        "filters": [
            {
              "key": "owner",
              "label": "Item",
              "type": "select | date | input",
              "rsql?": "stringa da passare come param",
              "customValue": {
                  "label": "zoon-client.w-advanced-search.label-between",
                  "fields": [
                    {
                      "type": "date",
                      "key": "update_from_date",
                      "label": "From"
                    },
                    {
                      "type": "date",
                      "key": "update_to_date",
                      "label": "To"
                    }
                  ]
              },
              "values": [ /// options per select o cosi via
                {
                  "key": "all",
                  "label": "filter_label_owner_all",
                  "rsql?": "stringa da passare come param"
                },
                {
                  "key": "itemsRequireMyAction",
                  "label": "filter_label_owner_itemsRequireMyAction",
                  "rsql?": "stringa da passare come param"
                },
                {
                  "key": "myTeamItems",
                  "label": "filter_label_owner_myTeamItems",
                  "rsql?": "stringa da passare come param"
                }
              ]
            }
          ]
        }
    }

#### Semplice select per form
    {
      "key": "reg",
      "label": "Regioni",
      "type": "select",
      "values": [ /// options per select
        {
          "key": "all",
          "label": "filter_label_owner_all",
        },
        {
          "key": "itemsRequireMyAction",
          "label": "filter_label_owner_itemsRequireMyAction",
        },
        {
          "key": "myTeamItems",
          "label": "filter_label_owner_myTeamItems",
        }
      ]
    }

## Search Paged - generic for favorite
    {
        id: string;
        idEntity: string;
        actions: [
            {
                id: string;
                idEntity: string;
                labelMultilingual": {"it": "Rifiuta", "en": "Refuses"}
            }
        ];
        describer: {
            favorite: boolean;
            blablabla: blablabla
        },
        properties: [
            name: string;
            value: string  | string[];
        ]
        
    }
