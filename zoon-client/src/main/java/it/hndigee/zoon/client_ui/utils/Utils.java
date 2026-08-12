package it.hndigee.zoon.client_ui.utils;

import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import it.hndigee.zoon.zoon_utils.utils.BaseUtils;
import lombok.extern.slf4j.Slf4j;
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
