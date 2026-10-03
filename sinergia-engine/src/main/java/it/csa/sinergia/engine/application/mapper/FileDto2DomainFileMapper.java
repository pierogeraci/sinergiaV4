package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

@Component
public class FileDto2DomainFileMapper implements InputObj2DomainObjMapper<FileDTO, FileModel> {


    @Override
    public FileModel inputRequestObj2DomainObj(FileDTO inputRequest) {

        if (inputRequest == null) return null;
        FileModel model = new FileModel();
        model.setFileType(inputRequest.getExtension());
        model.setContent(new ByteArrayInputStream(inputRequest.getFileContent()));
        model.setFileName(inputRequest.getName());
        return model;

    }

    @Override
    public FileDTO domainObj2InputRequestObj(FileModel domainObject) {
       //NON USATO
        if (domainObject == null) return null;
        FileDTO dto = new FileDTO();
        dto.setName(domainObject.getFileName());
        dto.setName(domainObject.getFileName());
        return dto;

    }


}
