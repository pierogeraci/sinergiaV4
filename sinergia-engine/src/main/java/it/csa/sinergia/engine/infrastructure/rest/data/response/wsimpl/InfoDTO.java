/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoDTO {
    private InfoProfileDTO profile;
    private InfoUserDTO user;
    private InfoRoleDTO role;
    private InfoRoleDefinitionDTO roleDefinition;
    private InfoGroupDTO group;
    private Boolean useActiveDirectory;
    private Boolean superAdmin;
}
