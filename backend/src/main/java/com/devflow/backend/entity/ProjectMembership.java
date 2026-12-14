package com.devflow.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.annotation.CreatedDate;

import com.devflow.backend.enums.ProjectRole;

@Entity
@Table(name = "project_memberships")
@EntityListeners(AuditingEntityListener.class)
public class ProjectMembership {

    protected ProjectMembership() {
        // default constructer
    }

    public ProjectMembership(User user, Project project, ProjectRole role) {
        this.user = user;
        this.project = project;
        this.role = role;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "membership_id")
    private UUID membershipId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private ProjectRole role;

    @CreatedDate
    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    public User getUser() {
        return user;
    }

    public Project getProject() {
        return project;
    }

    public ProjectRole getRole() {
        return role;
    }

    public void changeRole(ProjectRole role) {
        this.role = role;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

}
