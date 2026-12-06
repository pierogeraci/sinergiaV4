package it.csa.sinergia.engine.domain.model;

import lombok.Data;
import org.bson.types.ObjectId;

import java.io.InputStream;
import java.util.Date;
import java.util.List;

@Data
public class FileModel
{

    private InputStream content;
    private String fileName;
    private String contentType;
    private String fileType;
    private String description;
    private String creationProfile;
    private Date creationDate;
    private String modificationProfile;
    private Date modificationDate;
    //private List<String> pastProcessAssigners;
    //private String itemName;
    private String itemId;
    private String increaseType;
    private String versionNumber;
    private String tenantId;
    private String mimeType;
    private ObjectId id;


}
