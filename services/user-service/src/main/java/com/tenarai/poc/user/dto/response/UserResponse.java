package com.tenarai.poc.user.dto.response;

import com.tenarai.poc.user.entity.RoleName;

import java.time.LocalDateTime;
import java.util.Set;

public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private Set<RoleName> roles;
    private LocalDateTime createdAt;

    public UserResponse() {
    }

    public UserResponse(
            Long id,
            String name,
            String email,
            Set<RoleName> roles,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.roles = roles;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Set<RoleName> getRoles() {
        return roles;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}