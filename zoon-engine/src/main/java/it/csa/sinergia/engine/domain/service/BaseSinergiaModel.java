package it.csa.sinergia.engine.domain.service;

import lombok.*;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BaseSinergiaModel {
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private String cancellationUser;
    private Date cancellationDate;
    private Date endDate;
}
