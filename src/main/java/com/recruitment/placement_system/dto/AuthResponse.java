package com.recruitment.placement_system.dto;

import com.recruitment.placement_system.entity.Role;

public class AuthResponse {

    private String token;
    private String refreshToken;
    private String type = "Bearer";
    private Long id;
    private Long userId;
    private String email;
    private String fullName;
    private Role role;
    private Boolean isVerified;

    public AuthResponse(String token, String refreshToken, Long id, String email, String fullName, Role role, Boolean isVerified) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.type = "Bearer";
        this.id = id;
        this.userId = id;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.isVerified = isVerified;
    }

    public AuthResponse(String token, Long id, String email, String fullName, Role role, Boolean isVerified) {
        this(token, null, id, email, fullName, role, isVerified);
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Boolean getIsVerified() { return isVerified; }
    public void setIsVerified(Boolean isVerified) { this.isVerified = isVerified; }
}
