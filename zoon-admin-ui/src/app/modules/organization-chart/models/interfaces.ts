import {baseZoonDocument} from '../../shared/models/general-interface';
import {IJob} from '../../entity-manage/models/interfaces';

export interface IUser extends baseZoonDocument {
  id?: string;
  firstName: string;
  lastName: string;
  username: string;
  email: string;
  password?: string;
  enabled: boolean;
  searchable: boolean;
  defaultProfile: IProfile;
}

export interface IGroup extends baseZoonDocument {
  id?: string;
  name: string;
  label: string;
  enabled: boolean;
  searchable: boolean;
  parentId?: string;      // id parent group
  containerGroup: string; // label parent group
  childrenGroups?: IGroup[];
  childrenRoles?: IRole[];
  children?: any[];
  icon?: string;
  actions?: {
    matMenuActions?: any[];
    deleteAction?: boolean;
  };
  new?: boolean;
}

export interface IApplicationRole extends baseZoonDocument {
  id?: string;
  parentId: string;
  roleName: string;
  description: boolean;
  zoonJobs: IJob[];
}

export interface OrganizationChartMenuEvent {
  type: 'refresh' | 'update' | 'selected-node' | 'navigate-to-node';
  data?: any;
}

export interface IRole extends baseZoonDocument {
  id: string;
  label: string;
  name: string;
  enabled: boolean;
  searchable: boolean;
  associatedGroupId: string;
  associatedGroupName: string;
  applicationRoleKey: string;
  applicationRoleName: string;
}

export interface IProfile extends baseZoonDocument {
  userFullName?: string;
  userId: string;
  searchable: boolean;
  enabled: boolean;
  id: string;
  label: string;
  name: string;
  //type: string;
  roleId?: string;
  roleName?: string;
  //email: string;
}
