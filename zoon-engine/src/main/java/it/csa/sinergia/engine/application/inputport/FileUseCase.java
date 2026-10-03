package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;

public interface FileUseCase {
    Object uploadFile(FileModel fileDTO);

    FileDTO downloadFile(String entityId, String version, String tenantId);

    FileDTO downloadMultiFile(String entityIds, String tenantId);
}
