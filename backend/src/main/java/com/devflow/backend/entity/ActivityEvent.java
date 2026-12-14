package com.devflow.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.devflow.backend.enums.ActivityEntityType;

@Entity
@Table(name = "activity_events")
@EntityListeners(AuditingEntityListener.class)
public class ActivityEvent {

    protected ActivityEvent() {
    }

    public ActivityEvent(
            Project project,
            User actor,
            String eventType,
            ActivityEntityType entityType,
            UUID entityId,
            String description,
            Map<String, Object> metadata) {
        this.project = project;
        this.actor = actor;
        this.eventType = eventType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.description = description;
        this.metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "activity_id")
    private UUID activityId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 30)
    private ActivityEntityType entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(name = "description", nullable = false)
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public UUID getActivityId() {
        return activityId;
    }

    public Project getProject() {
        return project;
    }

    public User getActor() {
        return actor;
    }

    public String getEventType() {
        return eventType;
    }

    public ActivityEntityType getEntityType() {
        return entityType;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
