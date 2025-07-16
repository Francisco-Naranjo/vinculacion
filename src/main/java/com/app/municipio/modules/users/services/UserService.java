package com.app.municipio.modules.users.services;

import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.modules.users.dto.UserRegisterDto;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.models.Authorities;
import com.app.municipio.modules.users.models.enums.UserRoles;
import com.app.municipio.modules.users.repositories.AuthoritiesRepository;
import com.app.municipio.modules.users.repositories.UsersRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.passay.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Arrays;
import java.util.Set;

@Log4j2
@Validated
@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UsersRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthoritiesRepository authorityRepository;

    public void registerUser(@Valid UserRegisterDto dto) {
        var user = buildUser(dto);
        user.setRoles(Set.of(getAuthority(UserRoles.USER)));
        user.setEnabled(false);
        userRepository.save(user);
        log.info("Usuario registrado pendiente de aprobación: {}", user.getEmail());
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

}
