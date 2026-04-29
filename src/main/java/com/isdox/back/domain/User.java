package com.isdox.back.domain;

import lombok.ToString;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.TenantId;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "app_users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Email
    @NotBlank
    @Column(unique = true, nullable = false)
    private String email;

    @JsonIgnore
    @NotBlank
    @Column(nullable = false)
    @ToString.Exclude
    private String passwordHash;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String firstName;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(name = "profile_image_url")
    private String profileImageUrl;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IdentityType identityType;

    @NotBlank
    @Column(unique = true, nullable = false)
    private String identityNumber;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    private Set<UserRole> roles;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_departments",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "department_id")
    )
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Set<Department> departments;

    @Builder.Default
    @Column(nullable = false)
    private boolean isActive = true;

    private LocalDateTime anonymizedAt;

    @TenantId
    @Column(name = "institution_id")
    private UUID institutionId;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", insertable = false, updatable = false)
    private Institution institution;

    @CreatedBy
    @Column(updatable = false)
    private UUID createdBy;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public void anonymize(String deletedEmailDomain, String anonymizedPrefix, String deletedValue) {
        this.isActive = false;
        this.anonymizedAt = LocalDateTime.now();
        this.email = this.id.toString() + deletedEmailDomain;
        this.firstName = anonymizedPrefix + this.id.toString().substring(0, 8);
        this.lastName = deletedValue;
        this.identityNumber = anonymizedPrefix + UUID.randomUUID().toString().substring(0, 8);
        this.passwordHash = "DELETED_" + UUID.randomUUID();
        this.profileImageUrl = null;
        if (this.departments != null) {
            this.departments.clear();
        }
        if (this.roles != null) {
            this.roles.clear();
        }
    }
}
