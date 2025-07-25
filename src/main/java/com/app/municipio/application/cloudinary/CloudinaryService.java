package com.app.municipio.application.cloudinary;

import com.app.municipio.application.exceptions.ClientException;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Log4j2
@SuppressWarnings("unchecked")
public class CloudinaryService {
    private final Cloudinary cloudinary;

    private static final String IMAGE_RESOURCE_TYPE = "image";

    /**
     * Sube un archivo a Cloudinary
     * @param file archivo a subir (imagen o PDF)
     * @param folder carpeta de destino en Cloudinary (opcional)
     * @return URL segura del archivo subido
     * @throws IOException si ocurre un error durante la subida
     */
    public List<String> uploadFile(MultipartFile file, String folder) throws IOException {
        log.info("Iniciando subida de archivo: {} a la carpeta: {}", file.getOriginalFilename(), folder);
        ArrayList<String> data = new ArrayList<>();
        try {
            Map<String, Object> uploadParams = ObjectUtils.asMap(
                    "resource_type", "auto",
                    "folder", folder != null ? folder : "uploads",
                    "use_filename", true,
                    "unique_filename", true,
                    "overwrite", false
            );

            Map<String, Object> uploadResult = cloudinary.uploader().upload(file.getBytes(), uploadParams);

            String secureUrl = (String) uploadResult.get("secure_url");
            String publicId = (String) uploadResult.get("public_id");
            String resourceType = (String) uploadResult.get("resource_type");
            log.info("Archivo subido exitosamente. URL: {}, Public ID: {}", secureUrl, publicId);
            data.add(secureUrl);
            data.add(publicId);
            data.add(resourceType);
            return data;

        } catch (IOException e) {
            log.error("Error al subir archivo: {}", e.getMessage(), e);
            throw new IOException("Error al subir el archivo a Cloudinary: " + e.getMessage(), e);
        }
    }

    /**
     * Sube un archivo a Cloudinary sin especificar carpeta
     * @param file archivo a subir
     * @return URL segura del archivo subido
     * @throws IOException si ocurre un error durante la subida
     */
    public List<String> uploadFile(MultipartFile file) throws IOException {
        return uploadFile(file, null);
    }

    /**
     * Descarga un archivo desde Cloudinary y lo retorna como ByteArray
     * @param secureUrl URL segura del archivo en Cloudinary
     * @return contenido del archivo como array de bytes
     * @throws IOException si ocurre un error durante la descarga
     */
    public byte[] downloadFile(String secureUrl) throws IOException {
        log.info("Iniciando descarga de archivo desde URL: {}", secureUrl);

        try {
            URI uri = URI.create(secureUrl);
            URL url = uri.toURL();

            try (InputStream inputStream = url.openStream();
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

                byte[] buffer = new byte[4096];
                int bytesRead;

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }

                byte[] fileContent = outputStream.toByteArray();
                log.info("Archivo descargado exitosamente. Tamaño: {} bytes", fileContent.length);

                return fileContent;
            }

        } catch (IOException e) {
            log.error("Error al descargar archivo desde {}: {}", secureUrl, e.getMessage(), e);
            throw new IOException("Error al descargar el archivo desde Cloudinary: " + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            log.error("URL inválida: {}", secureUrl, e);
            throw new IOException("URL inválida: " + secureUrl, e);
        }
    }

    /**
     * Obtiene la URL segura de un archivo ya subido en Cloudinary
     * @param publicId ID público del archivo en Cloudinary
     * @param resourceType tipo de recurso (image, video, raw)
     * @return URL segura del archivo
     */
    public String getSecureUrl(String publicId, String resourceType) {
        log.info("Obteniendo URL segura para publicId: {} con resourceType: {}", publicId, resourceType);

        try {
            String secureUrl = cloudinary.url()
                    .resourceType(resourceType != null ? resourceType : IMAGE_RESOURCE_TYPE)
                    .secure(true)
                    .generate(publicId);

            log.info("URL segura generada: {}", secureUrl);
            return secureUrl;

        } catch (Exception e) {
            log.error("Error al generar URL segura para {}: {}", publicId, e.getMessage(), e);
            throw new ClientException("Error al generar la URL segura: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Obtiene la URL segura de una imagen
     * @param publicId ID público del archivo
     * @return URL segura de la imagen
     */
    public String getSecureUrl(String publicId) {
        return getSecureUrl(publicId, IMAGE_RESOURCE_TYPE);
    }

    /**
     * Obtiene la URL segura de un PDF
     * @param publicId ID público del archivo
     * @return URL segura del PDF
     */
    public String getSecureUrlForPdf(String publicId) {
        return getSecureUrl(publicId, "raw");
    }

    /**
     * Elimina un archivo de Cloudinary
     * @param publicId ID público del archivo a eliminar
     * @param resourceType tipo de recurso
     * @return resultado de la operación
     * @throws IOException si ocurre un error durante la eliminación
     */
    public Map<String, Object> deleteFile(String publicId, String resourceType) throws IOException {
        log.info("Eliminando archivo con publicId: {} y resourceType: {}", publicId, resourceType);

        try {
            Map<String, Object> deleteParams = ObjectUtils.asMap(
                    "resource_type", resourceType != null ? resourceType : IMAGE_RESOURCE_TYPE
            );

            Map<String, Object> result = cloudinary.uploader().destroy(publicId, deleteParams);
            log.info("Archivo eliminado. Resultado: {}", result);

            return result;

        } catch (IOException e) {
            log.error("Error al eliminar archivo {}: {}", publicId, e.getMessage(), e);
            throw new IOException("Error al eliminar el archivo de Cloudinary: " + e.getMessage(), e);
        }
    }

    /**
     * Elimina una imagen de Cloudinary
     * @param publicId ID público de la imagen
     * @return resultado de la operación
     * @throws IOException si ocurre un error
     */
    public Map<String, Object> deleteFile(String publicId) throws IOException {
        return deleteFile(publicId, IMAGE_RESOURCE_TYPE);
    }

}
