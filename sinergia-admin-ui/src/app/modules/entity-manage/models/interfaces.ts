/**
 * Entity manage interfaces
 */
import {baseSinergiaDocument} from '../../shared/models/general-interface';
import {IEntityFoldersColumnConfig} from './entity-folders-column-config';

// entity Interface
export interface IEntity extends baseSinergiaDocument{
  id?: string;
  entityName: string;
  parentId: string;
  parentDisplayName: string;
  custom: boolean;
  labelSingleIT: string;
  labelSingleEN: string;
  labelMultiIT: string;
  labelMultiEN: string;
  icon: string;
  color: string;
  searchable: boolean;
  validationRuleId: string;
  securityRuleId: string;
  titleRuleId: string;
  templateHtml?: string;
  jsScript: string;
  defaultWorkflowId: string;
  defaultLayoutId: string; // layout associato (vuoto = primo layout disponibile)
  openPropertyName?: string | null; // nome tecnico del campo Apri, scelta unica per entità
  tableColumnOrder?: string[] | null; // ordine delle colonne nelle liste Client: null conserva, [] ordine naturale
  defaultLayoutDisplayName?: string;
  properties: IProperty[];
  structuredProperties: IStructuredProperty[];
  contents: IContent[];
  permissions: IPermission[];
  actions: IAction[];
  tasks: any[]; // todo inserire interfaccia
  jobs: IJob[];
  policies: IPolicy[];
  workflows: IWorkflow[];
  layouts: ILayout[];
  deliveryStatus: number; //0 not versionig | 1 versioning
  sinergiaDoc: boolean; // flg type entity is sinergiaDoc
  systemEntity: boolean; // flg entity is sistem (true) or custom (false)
  sinergiaEntity:boolean;
  sinergiaNote:boolean;
  sinergiaAttachment: boolean; // flg entity enables attachment tab in Client UI
  sinergiaTag: boolean; // flg entity enables tag management in Client UI (replaces tagAddable/tagRemovable)
  sinergiaFolder: boolean; // flg entity marks items as navigable containers (folders) in Client UI
  foldersColumnConfig?: IEntityFoldersColumnConfig; // configurazione della colonna virtuale Cartelle nelle tabelle Client
  showAuditColumns?: boolean; // true = liste del Client mostrano creato/modificato il/da (proprietà di sistema virtuali)
  showInClientCatalog: boolean; // true = entity can appear as a tab in the Client UI catalog; false = usable only as content of another entity
  creatable: boolean; // true = bottone Crea visibile nel Client UI, false = nascosto
}

export interface IEntitySyncStatus {
  status: 'UNKNOWN' | 'PENDING' | 'PROCESSED' | 'ERROR';
  eventId?: string | null;
  lastAttemptDate?: string | Date | null;
  errorMessage?: string | null;
}

// property interface
export interface IProperty extends baseSinergiaDocument {
  id?: string;
  systemProperty?: boolean;
  entityId?: string;
  structuredId?: string;
  propertyName: string;
  labelIT: string;
  labelEN: string;
  placeholderIT: string;
  placeholderEN: string;
  type: string;
  widget: string;
  datePattern?: string;
  entityReferenceList: any;
  multipleLookup?: boolean;
  createAction?: boolean;
  multiple?: boolean;
  filters?: string;
  option: string;
  stringValue?: string;
  ruleValueId?: string;
  ruleValueDisplayName?: string;
  validator?: string;
  listener?: string;
  searchable: boolean;
  sortable: boolean;
  tableColumn: boolean;
  lookupTableColumn: boolean;
}

export interface IPropertyFormConfig {
  type: string,
  values: any,
  multipleLookup: boolean,
  multiple: boolean,
  filters: boolean,
  entityType: boolean,
  actionCreation: boolean,
  placeholder: boolean,
  patterndate: any[]
}

export interface PropertyConfigMap {
  [key: string]: IPropertyFormConfig
}


// Property form const
export const PROPERTY_OPTION = {
  NONE: "NONE",
  STRING: "STRING",
  RULE: "RULE"
};

// job interface
export interface IJob extends baseSinergiaDocument {
  id: string;
  jobName: string;
  label: string;
  entityId?: string;
  entityName?: string;
  actions: IAction[];
  permissions: IPermission[];
}

// action interface
export interface IAction extends baseSinergiaDocument {
  id: string;
  name: string;
  labelIT: string;
  labelEN: string;
  entityId: string;
  ruleId: string;
  ruleDisplayName: string;
  components?: IComponents[];
  preExecutionScript?: string;
  postExecutionScript?: string;
  hidingCondition?: string;
  disabledCondition?: string;
  confirmationMessage?: string;
  workflowOutcome?: string;
  cssClass?: string;
  icon?: string;
  iconColor?: string;
  type?: string;
}

// todo maxi verificare con DTO BE (aggiungere attributo/i per le prop figlie delle structure)
export interface IComponents {
  id: string;
  content: boolean;
  properties: boolean;
  structuredProperties: boolean;
  name: string;
  subName: string;
  enLabel: string;
  structuredPropertyParentId?:string;
  systemProperty?: boolean;
  // Solo per i contenuti: true = contenuto per riferimento (cartelle), mai collocabile nella form.
  byReference?: boolean;
}

//Permission interface
export interface IPermission extends baseSinergiaDocument {
  id: string;
  name: string;
  label: string;
  entityId: string;
  readableProperties: IComponents[];
  writableProperties: IComponents[];
  addableProperties: IComponents[];
  removableProperties: IComponents[];
  // tagAddable/tagRemovable sono stati sostituiti dal flag sinergiaTag sull'entità.
  // Mantenuti opzionali per compatibilità con dati legacy.
  /** @deprecated usa sinergiaTag sull'entità */
  tagAddable?: boolean;
  /** @deprecated usa sinergiaTag sull'entità */
  tagRemovable?: boolean;
}

export interface IWorkflow extends baseSinergiaDocument {
  id: string;
  name: string;
  label: string;
  entityId: string;
  process: IProcess;
  dataBindings?: IDataBinding[];
}

export interface IDataBinding {
  propertyName: string;
  variableName: string;
}

export interface IProcess {
  container: string;
  jbpmId: string;
  id: string;
  nodes?: INode[];
}

export interface INode {
  id: string;
  jbpmId: number;
  policyName?: string;
  policyId: string;
  ruleId?: string;
  ruleName?: string;
  labelIT: string;
  labelEN: string;
}

export interface IPolicy extends baseSinergiaDocument {
  id: string;
  name: string;
  entityId: string;
  label: string;
  aces: IAce[];
}

export interface IAce {
  id: string;
  principalType: string;
  principalSourceType: string;
  principalValueId: string;
  principalValueName: string;
  jobs: IJob[];
}

export interface IWorkflowRequest {
  processId?: string;
  containerId: string;
}

export interface IContainerDefinition {
  containerId: string;
  containerName: string;
}

export interface IProcesDefinition {
  processId: string;
  processName: string;
  version: string;
  packageName: string;
  containerId: string;
}

export interface INodeDefinition {
  nodeId: number;
  name: string;
  uniqueId: string;
  type: string;
}
// property interface
export interface IStructuredProperty extends baseSinergiaDocument {
  id?: string;
  entityId?: string;
  name: string;
  labelIT: string;
  labelEN: string;
  placeholderIT: string;
  placeholderEN: string;
  entityDisplayName?: string;
  addRowListener: string;
  removeRowListener: string;
  properties: IProperty[];
}


export interface IContent extends baseSinergiaDocument {
  id?: string;
  content: IReference;
  entity: IReference;
  labelIT: string;
  labelEN: string;
  placeholderIT: string;
  placeholderEN: string;
  multiple: boolean;
  // Se true, il contenuto è un riferimento a un'istanza distinta (item con id proprio,
  // usato per la navigazione a cartelle) invece di un asset embedded nel padre.
  byReference?: boolean;
  // Nome del layout dell'entità contenuta usato per la form dell'elemento incorporato;
  // null = layout effettivo (associato, altrimenti il primo). Non ammesso per riferimento.
  layoutName?: string | null;
}

export  interface IReference {
  id: string;
  name: string;
  labelIT: string;
  labelEN: string;
  includeDescendants?: boolean;
}
// property interface
export interface IStructuredProperty extends baseSinergiaDocument {
  id?: string;
  entityId?: string;
  name: string;
  labelIT: string;
  labelEN: string;
  placeholderIT: string;
  placeholderEN: string;
  entityDisplayName?: string;
  addRowListener: string;
  removeRowListener: string;
  properties: IProperty[];
}

// layput interface
export interface ILayout extends baseSinergiaDocument {
  id:string;
  name:string;
  entityId:string;
  entityName?:string;
  accordions:IAccordion[];
}

export interface IAccordion {
  id: string;
  name: string;
  labelIT: string;
  labelEN: string;
  row: number;
  mobile: IAccordionComponent[];
  tablet: IAccordionComponent[];
  laptop: IAccordionComponent[];
  desktop: IAccordionComponent[];
}

export interface IAccordionComponent {
  id: string;
  componentId: string;
  componentName: string;
  row: number;
  startingCol: number;
  endingCol:number;
  content: boolean;
  property: boolean;
  structProperty: boolean;
}
