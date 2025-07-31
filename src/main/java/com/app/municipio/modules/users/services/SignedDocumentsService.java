package com.app.municipio.modules.users.services;
import com.app.municipio.application.cloudinary.CloudinaryService;
import com.app.municipio.application.cloudinary.UploadFileInfo;
import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.application.utils.FileInfo;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.models.SignedDocuments;
import com.app.municipio.modules.users.repositories.SignedDocumentsRepository;
import com.app.municipio.modules.users.repositories.UsersRepository;
import com.app.municipio.utils.EmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.app.municipio.utils.EmailMessages;

import java.io.IOException;

import java.util.List;


@RequiredArgsConstructor
@Transactional
@Service
@Log4j2
public class SignedDocumentsService {
    private final SignedDocumentsRepository signedDocumentsRepository;
    private final CloudinaryService cloudinaryService;
    private final UsersRepository userRepository;
    private final EmailService emailService;



    /**
     * Sube el documento firmado de un usuario y guarda info en base de datos.
     *
     * @param file documento firmado (PDF o imagen)
     * @param userId id del usuario al que pertenece el documento
     * @return UploadFileInfo con info del archivo subido
     */
    public UploadFileInfo uploadSignedDocument(Long userId, MultipartFile file) {
        try {
            List<String> uploadResult = cloudinaryService.uploadFile(file, "documentos-firmados");

            var uploadInfo = UploadFileInfo.builder()
                    .secureUrl(uploadResult.get(0))
                    .publicId(uploadResult.get(1))
                    .resourceType(uploadResult.get(2))
                    .build();

            AppUser user = userRepository.findById(userId)
                    .orElseThrow(() -> new ClientException("Usuario no encontrado", HttpStatus.NOT_FOUND));

            var signedDocument = SignedDocuments.builder()
                    .signedUrl(uploadInfo.getSecureUrl())
                    .publicId(uploadInfo.getPublicId())
                    .fileType(uploadInfo.getResourceType())
                    .appUser(user)
                    .build();

            signedDocumentsRepository.save(signedDocument);

            return uploadInfo;

        } catch (IOException e) {
            log.error("Error al subir documento firmado: {}", e.getMessage());
            throw new ClientException("No se pudo subir el documento firmado", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Obtiene el documento firmado de un usuario
     */
    public FileInfo getSignedDocumentFile(Long userId) {
        try {
            var signedDoc = signedDocumentsRepository.findByAppUserId(userId)
                    .orElseThrow(() -> new ClientException("Documento firmado no encontrado", HttpStatus.NOT_FOUND));

            byte[] content = cloudinaryService.downloadFile(signedDoc.getSignedUrl());

            String contentType = determineContentType(signedDoc.getFileType());
            String filename = generateFilename(userId, signedDoc.getFileType());

            return FileInfo.of(filename, contentType, content);

        } catch (IOException e) {
            throw new ClientException("Error al obtener el documento firmado", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String determineContentType(String resourceType) {
        return switch (resourceType.toLowerCase()) {
            case "image" -> "image/jpeg";
            case "raw" -> "application/pdf";
            default -> "application/octet-stream";
        };
    }

    private String generateFilename(Long userId, String resourceType) {
        String extension = getFileExtension(resourceType);
        return "documento_firmado_" + userId + extension;
    }

    private String getFileExtension(String resourceType) {
        return switch (resourceType.toLowerCase()) {
            case "image" -> ".jpg";
            case "raw" -> ".pdf";
            default -> "";
        };
    }
    @Transactional
    public void reviewSignedDocument(Long userId, boolean approved) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException("Usuario no encontrado", HttpStatus.NOT_FOUND));

        SignedDocuments signedDoc = signedDocumentsRepository.findByAppUserId(userId)
                .orElseThrow(() -> new ClientException("Documento firmado no encontrado", HttpStatus.NOT_FOUND));

        if (approved) {
            user.setDocumentsComplete(true);
            userRepository.save(user);
            // Enviar correo de aprobación
            String subject = EmailMessages.getStatusSubject("Aprobada");
            String body = EmailMessages.getApprovalSignedMessage(user.getName());
            emailService.sendEmail(user.getEmail(), subject, body);
        } else {
            try {
                cloudinaryService.deleteFile(signedDoc.getPublicId(), signedDoc.getFileType());
            } catch (IOException e) {
                throw new ClientException("No se pudo eliminar el archivo firmado", HttpStatus.INTERNAL_SERVER_ERROR);
            }
            signedDoc.setAppUser(null);
            signedDocumentsRepository.delete(signedDoc);
            // isDocumentsComplete se queda igual
            String subject = EmailMessages.getStatusSubject("Rechazada");
            String body = EmailMessages.getRejectionSignedMessage(user.getName());
            emailService.sendEmail(user.getEmail(), subject, body);
        }
    }

}
