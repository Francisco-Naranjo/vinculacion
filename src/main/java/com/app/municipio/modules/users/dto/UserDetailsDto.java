package com.app.municipio.modules.users.dto;

import lombok.Builder;
import lombok.Data;
import java.util.Set;

@Data
@Builder
public class UserDetailsDto {
    private Long id;
    private String name;
    private String lastname;
    private String email;
    private String phone;
    private String address;
    private String username;
    private String identification;
    private boolean enabled;
    private Set<String> roles;
}