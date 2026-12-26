package com.devflow.backend.entity;

import jakarta.persistence.*;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;
import java.util.UUID;

import com.devflow.backend.enums.InvitationStatus;
import com.devflow.backend.enums.ProjectRole;

@Entity
@Table(name = "invitations")
@EntityListeners(AuditingEntityListener.class)
public class Invitation {

    protected Invitation() {
    }

    public Invitation(Project project, User inviter, String inviteeEmail,
            String tokenHash, ProjectRole role, Instant expiresAt) {
        if (role == ProjectRole.OWNER) {
            throw new IllegalArgumentException(
                    "An invitation cannot grant OWNER role");
        }

        this.project = project;
        this.inviter = inviter;
        this.inviteeEmail = inviteeEmail;
        this.tokenHash = tokenHash;
        this.role = role;
        this.expiresAt = expiresAt;
        this.status = InvitationStatus.PENDING;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "invitation_id")
    private UUID invitationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inviter_id")
    private User inviter;

    @Column(name = "invitee_email", nullable = false, length = 255)
    private String inviteeEmail;

    @Column(name = "token_hash", nullable = false, length = 255)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private ProjectRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private InvitationStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    public void accept() {
        ensurePending();

        if (isExpired(Instant.now())) {
            expire();
            throw new IllegalStateException("This invitation has expired");
        }

        this.status = InvitationStatus.ACCEPTED;
        this.respondedAt = Instant.now();
    }

    public void reject() {
        ensurePending();
        this.status = InvitationStatus.REJECTED;
        this.respondedAt = Instant.now();
    }

    public void revoke() {
        ensurePending();
        this.status = InvitationStatus.REVOKED;
        this.respondedAt = Instant.now();
    }

    public void expire() {
        ensurePending();
        this.status = InvitationStatus.EXPIRED;
        this.respondedAt = Instant.now();
    }

    private void ensurePending() {
        if (this.status != InvitationStatus.PENDING) {
            throw new IllegalStateException(
                    "Invitation is already responded or expired!");
        }
    }

    private boolean isExpired(Instant now) {
        return !now.isBefore(this.expiresAt);
    }

    public UUID getInvitationId() {
        return invitationId;
    }

    public Project getProject() {
        return project;
    }

    public User getInviter() {
        return inviter;
    }

    public String getInviteeEmail() {
        return inviteeEmail;
    }

    public ProjectRole getRole() {
        return role;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }
}
