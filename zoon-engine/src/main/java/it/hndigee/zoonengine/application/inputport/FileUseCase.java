package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.FileModel;
import it.hndigee.zoonengine.infrastructure.rest.data.request.wsimpl.FileDTO;

public interface FileUseCase {
    Object uploadFile(FileModel fileDTO);

    FileDTO downloadFile(String entityId, String version, String tenantId);

    FileDTO downloadMultiFile(String entityIds, String tenantId);
}
