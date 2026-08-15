package it.hndigee.zoon.zoon_utils.utils;

import it.hndigee.zoon.zoon_utils.model.FileDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.Base64;

public abstract class BaseUtils {

    /**
     * Restituisce il testo nella lingua specificata da un oggetto Multilingual.
     */
    public static String getMultilingualText(Multilingual multilingual, String lang) {
        if (multilingual == null) return null;
        Object val = multilingual.get(lang != null ? lang : Multilingual.IT);
        return val != null ? val.toString() : null;
    }

    /**
     * Converte un MultipartFile in un FileDTO.
     */
    public static FileDTO fromMultipartToFileDTO(MultipartFile file) {
        if (file == null) return null;
        FileDTO dto = new FileDTO();
        try {
            dto.setFileContent(file.getBytes());
            dto.setName(file.getOriginalFilename());
            dto.setContentType(file.getContentType());
            String originalFilename = file.getOriginalFilename();
            if (originalFilename != null && originalFilename.contains(".")) {
                dto.setExtension(originalFilename.substring(originalFilename.lastIndexOf('.') + 1));
            }
        } catch (Exception e) {
            // stub
        }
        return dto;
    }

    /**
     * Ridimensiona un'immagine avatar (stub).
     */
    public static byte[] resizeAvatar(byte[] input, int width, int height, int dpi, String outputFormat) {
        return input;
    }

    /**
     * Decodifica Base64 un header dalla request HTTP.
     * Firma: (HttpServletRequest request, String headerName) → String
     */
    public static String getDecodedHeaderParameterValue(HttpServletRequest request, String headerName) {
        if (request == null || headerName == null) return null;
        String value = request.getHeader(headerName);
        if (value == null) return null;
        try {
            return new String(Base64.getDecoder().decode(value));
        } catch (Exception e) {
            return value;
        }
    }

    /**
     * Overload per decodificare direttamente un valore Base64 già estratto.
     */
    public static String getDecodedHeaderParameterValue(String encodedValue) {
        if (encodedValue == null) return null;
        try {
            return new String(Base64.getDecoder().decode(encodedValue));
        } catch (Exception e) {
            return encodedValue;
        }
    }

    /**
     * Costruisce l'URL JCR di base da un FrameworkServerConfigDTO.
     * Usato da ConstantsUrl.Framework#getBaseUrl().
     */
    public static String getJcrURLFromFrameworkConfig(FrameworkServerConfigDTO config) {
        if (config == null) return "http://localhost:8085/ws-impl";
        String host = config.getServerNameAddress() != null ? config.getServerNameAddress() : "localhost";
        // La config può contenere lo schema nell'host (es. "http://localhost"): lo si rimuove.
        host = host.replaceFirst("^https?://", "");
        Integer port = config.getServerPort() != null ? config.getServerPort() : 8085;
        // Path base del framework: preso da webUrl se valorizzato, altrimenti /ws-impl (zoon-engine).
        String basePath = config.getWebUrl() != null && !config.getWebUrl().isBlank() ? config.getWebUrl() : "/ws-impl";
        if (!basePath.startsWith("/")) basePath = "/" + basePath;
        return "http://" + host + ":" + port + basePath;
    }
}
