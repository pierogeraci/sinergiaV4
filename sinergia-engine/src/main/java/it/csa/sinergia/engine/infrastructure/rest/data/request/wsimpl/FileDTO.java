/*
 * COPYRIGHT (C) 2006-2016 HNDigee S.r.l. All rights reserved.
 */
package it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileDTO {

    private String name;
    private String extension;
    private byte[] fileContent;

}
