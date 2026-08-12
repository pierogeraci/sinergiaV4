package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.Item;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_ERROR_CODE;

public class UnitTestMock {

    public static ZoonSDKService getZookSDKMock() {
        ZoonSDKService zoonSDKServiceMock = mock(ZoonSDKService.class);
        when(zoonSDKServiceMock.createItem(any(), any())).thenThrow(new TechnicalException("Mocked exception for createItem", TECHNICAL_ERROR_ERROR_CODE, new RuntimeException()));
        return zoonSDKServiceMock;
    }

    @Test
    @DisplayName("CreateItem - should return technical exception")
    void should_throw_technical_exception_when_save_returns_null_document() {

        ZoonSDKService zookSDKMock = getZookSDKMock();

        // arrange
        Item item = new Item();

        // act & assert
        Assertions.assertThrows(TechnicalException.class, () ->
                zookSDKMock.createItem(item, Map.of())
        );
    }

}
