/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VersionDTO {

    private String preview;
    private String version;
    private Object lastModifiedBy;
    private String lastModified;
    private String originalFileName;
    private String restoredFrom;

}
