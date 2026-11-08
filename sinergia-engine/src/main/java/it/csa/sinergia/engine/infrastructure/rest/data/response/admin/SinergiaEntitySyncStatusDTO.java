package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import java.util.Date;

public record SinergiaEntitySyncStatusDTO(
        String status,
        String eventId,
        Date lastAttemptDate,
        String errorMessage
) {
}