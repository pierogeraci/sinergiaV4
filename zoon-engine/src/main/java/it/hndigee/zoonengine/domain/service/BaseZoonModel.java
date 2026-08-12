package it.hndigee.zoonengine.domain.service;

import lombok.*;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BaseZoonModel {
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private String cancellationUser;
    private Date cancellationDate;
    private Date endDate;
}
