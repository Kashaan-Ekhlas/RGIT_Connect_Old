package com.rgitconnect.auth;

import com.rgitconnect.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "confirmation_tokens")
public class ConfirmationToken {

    @Id
    @Column(length = 64)
    private String token;

    @ManyToOne(optional = true)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "pending_username", nullable = false)
    private String pendingUsername;

    @Column(name = "pending_email", nullable = false)
    private String pendingEmail;

    @Column(name = "pending_password", nullable = false, length = 100)
    private String pendingPassword;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getPendingUsername() { return pendingUsername; }
    public void setPendingUsername(String pendingUsername) { this.pendingUsername = pendingUsername; }
    public String getPendingEmail() { return pendingEmail; }
    public void setPendingEmail(String pendingEmail) { this.pendingEmail = pendingEmail; }
    public String getPendingPassword() { return pendingPassword; }
    public void setPendingPassword(String pendingPassword) { this.pendingPassword = pendingPassword; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
}
