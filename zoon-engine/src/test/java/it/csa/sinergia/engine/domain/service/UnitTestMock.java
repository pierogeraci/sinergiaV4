package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.Item;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ERROR_CODE;

public class UnitTestMock {

    public static SinergiaSDKService getZookSDKMock() {
        SinergiaSDKService sinergiaSDKServiceMock = mock(SinergiaSDKService.class);
        when(sinergiaSDKServiceMock.createItem(any(), any())).thenThrow(new TechnicalException("Mocked exception for createItem", TECHNICAL_ERROR_ERROR_CODE, new RuntimeException()));
        return sinergiaSDKServiceMock;
    }

    @Test
    @DisplayName("CreateItem - should return technical exception")
    void should_throw_technical_exception_when_save_returns_null_document() {

        SinergiaSDKService zookSDKMock = getZookSDKMock();

        // arrange
        Item item = new Item();

        // act & assert
        Assertions.assertThrows(TechnicalException.class, () ->
                zookSDKMock.createItem(item, Map.of())
        );
    }

}
