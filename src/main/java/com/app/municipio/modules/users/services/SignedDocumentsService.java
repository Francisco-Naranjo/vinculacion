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



}
