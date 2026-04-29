package com.isdox.back.domain;

import lombok.ToString;
import lombok.EqualsAndHashCode;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.TenantId;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "registry_entries", uniqueConstraints = {
        @UniqueConstraint(name = "uq_registry_entries_tenant_year_num", columnNames = {"institution_id", "registration_year", "registration_number"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false, unique = true)
    private Dossier dossier;

    @NotNull
    @Column(name = "registration_number", nullable = false)
    private Long registrationNumber;

    @NotNull
    @Column(name = "registration_year", nullable = false)
    private Integer registrationYear;

    @NotNull
    @Column(nullable = false)
    private LocalDate registrationDate;

    private String externalDocNumber;

    @NotBlank
    @Column(nullable = false)
    private String sender;

    @NotBlank
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String summary;

    private LocalDate dispatchDate;

    private String recipient;

    private Long linkedRegistrationNumber;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registered_by_id", nullable = false)
    private User registeredBy;

    @TenantId
    @Column(name = "institution_id")
    private UUID institutionId;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", insertable = false, updatable = false)
    private Institution institution;
}
