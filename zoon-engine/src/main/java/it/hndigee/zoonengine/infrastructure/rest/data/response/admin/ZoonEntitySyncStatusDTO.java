package it.hndigee.zoonengine.infrastructure.rest.data.response.admin;

import java.util.Date;

public record ZoonEntitySyncStatusDTO(
        String status,
        String eventId,
        Date lastAttemptDate,
        String errorMessage
) {
}