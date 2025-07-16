package com.app.municipio.modules.users.services;

import java.util.List;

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
}

