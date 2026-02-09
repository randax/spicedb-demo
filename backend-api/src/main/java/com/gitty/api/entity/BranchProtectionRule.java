package com.gitty.api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "branch_protection_rules")
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BranchProtectionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repository_id", nullable = false)
    private Repository repository;

    @Column(name = "branch_pattern", nullable = false)
    private String branchPattern;

    @Column(name = "require_pull_request", nullable = false)
    @Builder.Default
    private Boolean requirePullRequest = true;

    @Column(name = "required_approvals", nullable = false)
    @Builder.Default
    private Integer requiredApprovals = 1;

    @Column(name = "require_code_owner_approval", nullable = false)
    @Builder.Default
    private Boolean requireCodeOwnerApproval = false;

    @Column(name = "require_status_checks", nullable = false)
    @Builder.Default
    private Boolean requireStatusChecks = false;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "branchProtectionRule", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<RequiredReviewerTeam> requiredReviewerTeams = new ArrayList<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BranchProtectionRule that = (BranchProtectionRule) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
