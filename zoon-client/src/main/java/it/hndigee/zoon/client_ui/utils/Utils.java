package it.hndigee.zoon.client_ui.utils;

import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import it.hndigee.zoon.zoon_utils.utils.BaseUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * {@value ConstantsDoc#CLASS_UTILS}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Component
public class Utils extends BaseUtils {

    public static boolean validationFileType(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType.equals(ConstantsParameters.FILE_TYPE_TXT) || contentType.equals(ConstantsParameters.FILE_TYPE_PDF)
                || contentType.equals(ConstantsParameters.FILE_TYPE_EXCEL03) || contentType.equals(ConstantsParameters.FILE_TYPE_POWER_POINT03)
                || contentType.equals(ConstantsParameters.FILE_TYPE_POWER_POINT07) || contentType.equals(ConstantsParameters.FILE_TYPE_EXCEL)
                || contentType.equals(ConstantsParameters.FILE_TYPE_WORD_DOC) || contentType.equals(ConstantsParameters.FILE_TYPE_WORD_DOCX)
                || contentType.equals(MimeTypeUtils.IMAGE_JPEG_VALUE) || contentType.equals(MimeTypeUtils.IMAGE_PNG_VALUE);
    }

    public static boolean validationFileSize(MultipartFile file) {
        return file.getSize() <= 25 * 1024 * 1024;
    }

    /**
     * Build the file name used in the Content-Disposition header, appending the extension
     * only when the name does not already carry it (the engine returns the full GridFS
     * file name, extension included).
     *
     * @param name      file name; may be null
     * @param extension file extension; may be null
     * @return the file name to expose to the browser
     */
    public static String buildFileName(String name, String extension) {
        String safeName = name == null ? "" : name.trim();

        if (extension == null || extension.isBlank()) {
            return safeName;
        }

        String suffix = extension.trim().startsWith(".") ? extension.trim() : "." + extension.trim();
        if (safeName.toLowerCase().endsWith(suffix.toLowerCase())) {
            return safeName;
        }

        return safeName + suffix;
    }

    /**
     * Resolve the media type used to serve an asset inline, starting from the file extension
     * stored with the asset (GridFS metadata `fileType`).
     * <p>
     * Only the formats a browser can safely render inline are mapped: everything else
     * (including SVG, which can carry active content) falls back to
     * {@code application/octet-stream} so the client shows the unsupported-format fallback
     * instead of rendering it.
     *
     * @param extension file extension, with or without the leading dot; may be null
     * @return the media type to use for the inline response, never null
     */
    public static MediaType resolveInlineMediaType(String extension) {
        if (extension == null || extension.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        String normalized = extension.trim().toLowerCase();
        if (normalized.startsWith(".")) {
            normalized = normalized.substring(1);
        }

        switch (normalized) {
            case "pdf":
                return MediaType.APPLICATION_PDF;
            case "jpg":
            case "jpeg":
                return MediaType.IMAGE_JPEG;
            case "png":
                return MediaType.IMAGE_PNG;
            case "gif":
                return MediaType.IMAGE_GIF;
            case "bmp":
                return MediaType.parseMediaType("image/bmp");
            case "webp":
                return MediaType.parseMediaType("image/webp");
            default:
                return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    public static byte[] resizeAvatar(byte[] content, String contentType) {
        try {
            final int IMG_HEIGHT = 200;
            final int IMG_WIDTH = 200;
            BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(content));
            int type = (bufferedImage.getTransparency() == Transparency.OPAQUE) ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
            BufferedImage bufferedImageResized = bufferedImage;
            int width = bufferedImage.getWidth();
            int height = bufferedImage.getHeight();
            do {
                if (width > IMG_WIDTH) {
                    width /= 2;
                    if (width < IMG_WIDTH) {
                        width = IMG_WIDTH;
                    }
                }
                if (height > IMG_HEIGHT) {
                    height /= 2;
                    if (height < IMG_HEIGHT) {
                        height = IMG_HEIGHT;
                    }
                }
                BufferedImage bufferedImageTemp = new BufferedImage(width, height, type);
                Graphics2D g2 = bufferedImageTemp.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(bufferedImageResized, 0, 0, width, height, null);
                g2.dispose();
                bufferedImageResized = bufferedImageTemp;
            } while (width != IMG_WIDTH || height != IMG_HEIGHT);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(bufferedImageResized, contentType, outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw new TechnicalException(ex);
        }
    }
}
