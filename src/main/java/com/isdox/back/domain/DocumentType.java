package com.isdox.back.domain;

import lombok.ToString;
import lombok.EqualsAndHashCode;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.TenantId;

import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "document_types", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"name", "institution_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentType {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @Min(1)
    private Integer retentionYears;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_department_id")
    private Department defaultDepartment;

    @ElementCollection
    @CollectionTable(name = "document_type_required_attachments", joinColumns = @JoinColumn(name = "document_type_id"))
    @Column(name = "attachment_type")
    private Set<String> requiredAttachmentTypes;

    @TenantId
    @Column(name = "institution_id")
    private UUID institutionId;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", insertable = false, updatable = false)
    private Institution institution;
}
