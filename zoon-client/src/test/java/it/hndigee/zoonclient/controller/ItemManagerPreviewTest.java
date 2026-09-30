package it.hndigee.zoonclient.controller;

import it.hndigee.zoon.client_ui.controllers.ItemManagerController;
import it.hndigee.zoon.client_ui.services.ItemService;
import it.hndigee.zoon.client_ui.utils.Utils;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.model.FileDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import javax.servlet.http.HttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the asset preview endpoint: the original content must be served inline
 * with its real media type, so the client can render images and PDF documents
 * instead of the reduced thumbnail. Formats a browser cannot display safely are
 * served as a generic binary stream, and the client falls back to the thumbnail.
 */
class ItemManagerPreviewTest {

    private ItemService itemService;
    private ItemManagerController controller;
    private HttpServletRequest request;

    private FileDTO buildFile(String name, String extension, byte[] content) {
        FileDTO fileDTO = new FileDTO();
        fileDTO.setName(name);
        fileDTO.setExtension(extension);
        fileDTO.setFileContent(content);
        return fileDTO;
    }

    @BeforeEach
    void setUp() {
        itemService = Mockito.mock(ItemService.class);
        request = Mockito.mock(HttpServletRequest.class);
        controller = new ItemManagerController(itemService);
    }

    @Test
    void previewServesAPdfInlineWithItsMediaType() {
        byte[] content = new byte[]{1, 2, 3, 4};
        Mockito.when(itemService.downloadFile("item-1", "1.1")).thenReturn(buildFile("TEST.pdf", "pdf", content));

        ResponseEntity<byte[]> response = controller.previewFile(request, "item-1", "1.1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(content);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(response.getHeaders().getContentLength()).isEqualTo(content.length);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).startsWith("inline;");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains("TEST.pdf");
        assertThat(response.getHeaders().getCacheControl()).contains("no-store");
    }

    @Test
    void previewServesAnImageInlineWithItsMediaType() {
        Mockito.when(itemService.downloadFile("item-1", null)).thenReturn(buildFile("photo", "PNG", new byte[]{9}));

        ResponseEntity<byte[]> response = controller.previewFile(request, "item-1", null);

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains("photo.PNG");
    }

    @Test
    void previewServesAnUnsupportedFormatAsBinaryStream() {
        Mockito.when(itemService.downloadFile("item-1", "1.0")).thenReturn(buildFile("notes.txt", "txt", new byte[]{7}));

        ResponseEntity<byte[]> response = controller.previewFile(request, "item-1", "1.0");

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @Test
    void previewFailsWhenTheFileIsNotAvailable() {
        Mockito.when(itemService.downloadFile("item-1", "1.0")).thenReturn(null);
        assertThrows(NotFoundException.class, () -> controller.previewFile(request, "item-1", "1.0"));

        Mockito.when(itemService.downloadFile("item-2", "1.0")).thenReturn(buildFile("empty.pdf", "pdf", null));
        assertThrows(NotFoundException.class, () -> controller.previewFile(request, "item-2", "1.0"));
    }

    @Test
    void mediaTypeIsResolvedFromTheFileExtension() {
        assertThat(Utils.resolveInlineMediaType("pdf")).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(Utils.resolveInlineMediaType(".Jpg")).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(Utils.resolveInlineMediaType("jpeg")).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(Utils.resolveInlineMediaType("gif")).isEqualTo(MediaType.IMAGE_GIF);
        assertThat(Utils.resolveInlineMediaType("bmp")).isEqualTo(MediaType.parseMediaType("image/bmp"));
        assertThat(Utils.resolveInlineMediaType("webp")).isEqualTo(MediaType.parseMediaType("image/webp"));
        // active content must not be rendered inline
        assertThat(Utils.resolveInlineMediaType("svg")).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
        assertThat(Utils.resolveInlineMediaType("docx")).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
        assertThat(Utils.resolveInlineMediaType(null)).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
        assertThat(Utils.resolveInlineMediaType("  ")).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @Test
    void fileNameKeepsASingleExtension() {
        assertThat(Utils.buildFileName("TEST.pdf", "pdf")).isEqualTo("TEST.pdf");
        assertThat(Utils.buildFileName("TEST", "pdf")).isEqualTo("TEST.pdf");
        assertThat(Utils.buildFileName("TEST", ".pdf")).isEqualTo("TEST.pdf");
        assertThat(Utils.buildFileName("TEST", null)).isEqualTo("TEST");
        assertThat(Utils.buildFileName(null, "pdf")).isEqualTo(".pdf");
    }
}
