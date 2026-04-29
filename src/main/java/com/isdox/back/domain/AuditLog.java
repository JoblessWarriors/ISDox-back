package com.isdox.back.domain;

import lombok.ToString;
import lombok.EqualsAndHashCode;
import com.isdox.back.domain.enums.AuditAction;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.TenantId;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(nullable = false)
    private UUID actorId;

    @NotBlank
    @Column(nullable = false)
    private String actorName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @NotBlank
    @Column(nullable = false)
    private String entityType;

    private String entityId;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String changes;

    private String ipAddress;

    @TenantId
    @Column(name = "institution_id")
    private UUID institutionId;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", insertable = false, updatable = false)
    private Institution institution;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant timestamp;
}
