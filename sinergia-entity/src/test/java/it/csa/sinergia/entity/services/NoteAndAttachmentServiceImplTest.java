package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsUrl;
import it.csa.sinergia.entity.utils.RestTemplateB2B;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NoteAndAttachmentServiceImplTest {
    @Test
    void successfulUploadRemainsSuccessfulWhenParentAuditFails() {
        RestTemplateB2B rest = mock(RestTemplateB2B.class);
        QueryService query = mock(QueryService.class);
        LogService log = mock(LogService.class);
        var service = new NoteAndAttachmentServiceImpl(log, rest, query);
        Object file = new Object();
        when(rest.postForObject(eq(ConstantsUrl.Framework.POST_ITEM_ATTACHMENT), eq(file),
                any(HttpHeaders.class), isNull(),
                eq(Map.of("itemId", "parent", "collectionName", "progettoInstances")), eq(Boolean.class)))
                .thenReturn(true);
        when(query.getItemByIdForLog("parent", "progettoInstances")).thenThrow(new RuntimeException("audit unavailable"));
        assertThat(service.saveAttachment("parent", "progettoInstances", file)).isTrue();
        verify(query).getItemByIdForLog("parent", "progettoInstances");
        verifyNoInteractions(log);
    }

    @Test
    void rejectedUploadDoesNotReportSuccessOrWriteAudit() {
        RestTemplateB2B rest = mock(RestTemplateB2B.class);
        QueryService query = mock(QueryService.class);
        LogService log = mock(LogService.class);
        var service = new NoteAndAttachmentServiceImpl(log, rest, query);
        when(rest.postForObject(eq(ConstantsUrl.Framework.POST_ITEM_ATTACHMENT), any(),
                any(HttpHeaders.class), isNull(), anyMap(), eq(Boolean.class))).thenReturn(false);
        assertThatThrownBy(() -> service.saveAttachment("parent", "progettoInstances", new Object()))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(query, log);
    }

    @Test
    void deletionUsesDedicatedAttachmentEndpointWithParentCollectionAndSafeAudit() {
        RestTemplateB2B rest = mock(RestTemplateB2B.class);
        QueryService query = mock(QueryService.class);
        LogService log = mock(LogService.class);
        var service = new NoteAndAttachmentServiceImpl(log, rest, query);
        when(rest.deleteForObject(eq(ConstantsUrl.Framework.DELETE_ITEM_ATTACHMENT),
                any(HttpHeaders.class), isNull(),
                eq(Map.of("itemId", "parent", "attachmentId", "attachment", "collectionName", "progettoInstances")),
                eq(Boolean.class))).thenReturn(true);
        when(query.getItemByIdForLog("parent", "progettoInstances")).thenReturn(new LinkedHashMap<>());
        doThrow(new RuntimeException("audit unavailable")).when(log).saveLogUser(any(), any(), any());
        assertThat(service.deleteAttachment("parent", "attachment", "progettoInstances")).isTrue();
        verify(query).getItemByIdForLog("parent", "progettoInstances");
    }
}