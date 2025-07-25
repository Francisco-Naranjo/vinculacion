package com.app.municipio.modules.users.services;

import com.app.municipio.application.cloudinary.CloudinaryService;
import com.app.municipio.application.cloudinary.UploadFileInfo;
import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.application.validations.annotation.FileSize;
import com.app.municipio.application.validations.annotation.FileType;
import com.app.municipio.modules.users.dto.UserRegisterDto;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.models.Authorities;
import com.app.municipio.modules.users.models.Certificates;
import com.app.municipio.modules.users.models.IdentityDocuments;
import com.app.municipio.modules.users.models.enums.UserRoles;
import com.app.municipio.modules.users.repositories.AuthoritiesRepository;
import com.app.municipio.modules.users.repositories.CertificatesRepository;
import com.app.municipio.modules.users.repositories.UserDocumentsRepository;
import com.app.municipio.modules.users.repositories.UsersRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.passay.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Log4j2
@Validated
@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UsersRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthoritiesRepository authorityRepository;
    private final CloudinaryService cloudinaryService;
    private final UserDocumentsRepository userDocumentsRepository;
    private final CertificatesRepository certificatesRepository;

    public void registerUser(
            @Valid
            UserRegisterDto dto,

            @FileType({"pdf", "jpg", "jpeg", "png"})
            @FileSize(max = 2, unit = FileSize.Unit.MB)
            MultipartFile identityDocument,

            @FileType({"pdf", "jpg", "jpeg", "png"})
            @FileSize(max = 2, unit = FileSize.Unit.MB)
            MultipartFile certificate
    ) {
        var userDocuments = uploadUserDocuments(identityDocument, certificate);
        try{
        var user = buildUser(dto);
        user.setRoles(Set.of(getAuthority(UserRoles.USER)));
        user.setEnabled(false);
        userRepository.save(user);

        userDocumentsRepository.save(buildIdentityDocument(userDocuments.getFirst(), user));
        certificatesRepository.save(buildCertificate(userDocuments.get(1), user));
        } catch (Exception e) {
            log.error("Error al registrar el usuario: {}", e.getMessage());
            rollback(userDocuments);
            throw new ClientException("Error al registrar el usuario", HttpStatus.INTERNAL_SERVER_ERROR);

        }
    }

    public void registerAdmin(@Valid UserRegisterDto dto) {
        var user = buildUser(dto);
        user.setRoles(Set.of(getAuthority(UserRoles.ADMIN)));
        user.setEnabled(true);
        userRepository.save(user);
    }


    private Authorities getAuthority(UserRoles role) {
        return authorityRepository.findByAuthority(role)
                .orElseThrow(() -> new ClientException("Rol no encontrado", HttpStatus.NOT_FOUND));
    }

    private void validateRegisterDto(@Valid UserRegisterDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new ClientException("El nombre de usuario ya se encuentra registrado", HttpStatus.BAD_REQUEST);
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new ClientException("Email ya se encuentra registrado", HttpStatus.BAD_REQUEST);
        }
        if (isPasswordInvalid(dto.getPassword())) {
            throw new ClientException(
                    "La contraseña debe ser entre 8 a 20 digitos y contener al menos una letra mayuscula, minuscula, un digito y un caracter especial",
                    HttpStatus.BAD_REQUEST);
        }
        if (userRepository.existsByIdentification(dto.getIdentification())) {
            throw new ClientException("La identificación ya se encuentra registrada", HttpStatus.BAD_REQUEST);
        }
    }

    private AppUser buildUser(@Valid UserRegisterDto dto) {
        validateRegisterDto(dto);
        return AppUser.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .email(dto.getEmail())
                .address(dto.getAddress())
                .name(dto.getName())
                .lastname(dto.getLastname())
                .idType(dto.getIdType())
                .identification(dto.getIdentification())
                .phone(dto.getPhone())
                .accountNonExpired(true)
                .credentialsNonExpired(true)
                .accountNonLocked(true)
                .build();
    }

    private boolean isPasswordInvalid(String password) {
        PasswordValidator validator = new PasswordValidator(Arrays.asList(
                new LengthRule(8, 20),
                new CharacterRule(EnglishCharacterData.UpperCase, 1),
                new CharacterRule(EnglishCharacterData.LowerCase, 1),
                new CharacterRule(EnglishCharacterData.Digit, 1),
                new CharacterRule(EnglishCharacterData.Special, 1),
                new WhitespaceRule()));
        RuleResult result = validator.validate(new PasswordData(password));
        return !result.isValid();
    }

    private IdentityDocuments buildIdentityDocument(UploadFileInfo fileInfo, AppUser appUser) {
        return  IdentityDocuments.builder()
                .personalIdUrl(fileInfo.getSecureUrl())
                .publicId(fileInfo.getPublicId())
                .fileType(fileInfo.getResourceType())
                .appUser(appUser)
                .build();
    }

    private Certificates buildCertificate(UploadFileInfo fileInfo, AppUser appUser) {
        return Certificates.builder()
                .certificatesUrl(fileInfo.getSecureUrl())
                .publicId(fileInfo.getPublicId())
                .fileType(fileInfo.getResourceType())
                .appUser(appUser)
                .build();
    }


    private List<UploadFileInfo> uploadUserDocuments(
            MultipartFile identityDocument,
            MultipartFile certificate
    ) {
        var filesToUpload = List.of(
                Map.entry(identityDocument, "identificaciones"),
                Map.entry(certificate, "certificados")
        );

        List<UploadFileInfo> results = new ArrayList<>();

        for (var fileEntry : filesToUpload) {
            try {
                var uploadData = cloudinaryService.uploadFile(fileEntry.getKey(), fileEntry.getValue());
                results.add(UploadFileInfo.builder()
                        .secureUrl(uploadData.get(0))
                        .publicId(uploadData.get(1))
                        .resourceType(uploadData.get(2))
                        .build());
            } catch (IOException e) {
                log.error("Error al subir el archivo {}: {}", fileEntry.getKey().getOriginalFilename(), e.getMessage());
                rollback(results);
                throw new ClientException("Error al subir los archivos de identificación", HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }

        return results;
    }



    public void rollback(@NotNull List<UploadFileInfo> savedFiles) {
        for (UploadFileInfo file : savedFiles) {
            try {
                cloudinaryService.deleteFile(file.getPublicId(), file.getResourceType());
            } catch (IOException e) {
                log.error("Error al eliminar el archivo {}: {}", file, e.getMessage());
            }
        }
    }

}
