package com.app.municipio.modules.users.services;

import java.util.List;

import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.modules.users.dto.WhoAmIDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import com.app.municipio.modules.users.dto.Request.UserApprovalRequest;
import com.app.municipio.modules.users.dto.Responses.PendingUserResponse;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.repositories.UsersRepository;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Log4j2
@Validated
@Service
@Transactional
@RequiredArgsConstructor
public class AdminService {
    private final UsersRepository usersRepository;

    public List<PendingUserResponse> getPendingUsers() {
        return usersRepository.findByEnabled(false).stream()
            .map(user -> new PendingUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getIdentification()
            ))
            .toList();
    }

    public void processUserApproval(UserApprovalRequest request) {
        AppUser user = usersRepository.findById(request.userId())
            .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (request.approve()) {
            user.setEnabled(true);
            usersRepository.save(user);
        } else {
            usersRepository.delete(user);
            // Puden usar para Enviar email con request.rejectionReason()
        }
    }
    public WhoAmIDto getUserDetailsById(Long id) {
        AppUser user = usersRepository.findById(id)
                .orElseThrow(() -> new ClientException("Usuario no encontrado", HttpStatus.NOT_FOUND));
        return mapToDto(user);
    }

    private WhoAmIDto mapToDto(AppUser user) {
        var roles = user.getRoles().stream().map(role -> role.getAuthority().name()).toList();
        return WhoAmIDto.builder()
                .id(user.getId())
                .name(user.getName())
                .lastname(user.getLastname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .address(user.getAddress())
                .username(user.getUsername())
                .identification(user.getIdentification())
                .enabled(user.isEnabled())
                .roles(roles)
                .build();
    }
}

