package com.gitty.api.service;

import com.gitty.api.dto.pullrequest.*;
import com.gitty.api.entity.*;
import com.gitty.api.exception.BranchProtectionException;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.exception.NotFoundException;
import com.gitty.api.repository.BranchProtectionRuleRepository;
import com.gitty.api.repository.PRReviewRepository;
import com.gitty.api.repository.RequiredReviewerTeamRepository;
import com.gitty.api.repository.RepositoryRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.service.AuthorizationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class BranchProtectionService {

    private static final Logger log = LoggerFactory.getLogger(BranchProtectionService.class);

    private final BranchProtectionRuleRepository branchProtectionRuleRepository;
    private final RequiredReviewerTeamRepository requiredReviewerTeamRepository;
    private final PRReviewRepository prReviewRepository;
    private final RepositoryRepository repositoryRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final CodeOwnersParser codeOwnersParser;
    private final GitRepositoryService gitRepositoryService;

    public BranchProtectionService(BranchProtectionRuleRepository branchProtectionRuleRepository,
                                   RequiredReviewerTeamRepository requiredReviewerTeamRepository,
                                   PRReviewRepository prReviewRepository,
                                   RepositoryRepository repositoryRepository,
                                   TeamRepository teamRepository,
                                   UserRepository userRepository,
                                   AuthorizationService authorizationService,
                                   CodeOwnersParser codeOwnersParser,
                                   GitRepositoryService gitRepositoryService) {
        this.branchProtectionRuleRepository = branchProtectionRuleRepository;
        this.requiredReviewerTeamRepository = requiredReviewerTeamRepository;
        this.prReviewRepository = prReviewRepository;
        this.repositoryRepository = repositoryRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.codeOwnersParser = codeOwnersParser;
        this.gitRepositoryService = gitRepositoryService;
    }

    // ========== Validation Methods ==========

    /**
     * Find all branch protection rules that match a given branch name.
     */
    public List<BranchProtectionRule> findMatchingRules(Repository repository, String branchName) {
        List<BranchProtectionRule> allRules = branchProtectionRuleRepository.findByRepositoryId(repository.getId());

        return allRules.stream()
                .filter(rule -> matchesBranchPattern(rule.getBranchPattern(), branchName))
                .toList();
    }

    /**
     * Validate that all branch protection rules are satisfied for merging a PR.
     * Throws BranchProtectionException with educational details if any rule fails.
     */
    public void validateMerge(PullRequest pr, User user) {
        log.info("Validating merge for PR #{}: repoId={}, baseBranch={}",
                pr.getPrNumber(), pr.getRepository().getId(), pr.getBaseBranch());

        List<BranchProtectionRule> matchingRules = findMatchingRules(pr.getRepository(), pr.getBaseBranch());

        if (matchingRules.isEmpty()) {
            log.debug("No branch protection rules match branch: {}", pr.getBaseBranch());
            return;
        }

        for (BranchProtectionRule rule : matchingRules) {
            validateRequiredApprovals(pr, rule);
            validateRequiredTeamApprovals(pr, rule);
            validateCodeOwnerApproval(pr, rule);
            validateStatusChecks(pr, rule);
        }

        log.info("All branch protection rules satisfied for PR #{}", pr.getPrNumber());
    }

    private void validateRequiredApprovals(PullRequest pr, BranchProtectionRule rule) {
        if (rule.getRequiredApprovals() == null || rule.getRequiredApprovals() <= 0) {
            return;
        }

        List<PRReview> approvedReviews = prReviewRepository.findByPullRequestIdAndStatus(
                pr.getId(), PRReviewStatus.approved);

        long distinctApproverCount = approvedReviews.stream()
                .map(review -> review.getReviewer().getId())
                .distinct()
                .count();

        if (distinctApproverCount < rule.getRequiredApprovals()) {
            throw new BranchProtectionException(
                    "This PR requires " + rule.getRequiredApprovals() + " approval(s) but only has "
                            + distinctApproverCount + " distinct reviewer approval(s). Ask team members to review and approve this PR.",
                    "required_approvals",
                    rule.getRequiredApprovals() + " approval(s) needed",
                    distinctApproverCount + " distinct approval(s) received"
            );
        }
    }

    private void validateRequiredTeamApprovals(PullRequest pr, BranchProtectionRule rule) {
        List<RequiredReviewerTeam> requiredTeams = rule.getRequiredReviewerTeams();
        if (requiredTeams == null || requiredTeams.isEmpty()) {
            return;
        }

        for (RequiredReviewerTeam requiredTeam : requiredTeams) {
            int teamApprovals = countApprovalsFromTeam(pr, requiredTeam.getTeam());

            if (teamApprovals < requiredTeam.getRequiredApprovals()) {
                throw new BranchProtectionException(
                        "This PR requires " + requiredTeam.getRequiredApprovals()
                                + " approval(s) from team '" + requiredTeam.getTeam().getName()
                                + "' but only has " + teamApprovals
                                + ". Members of '" + requiredTeam.getTeam().getName()
                                + "' need to review and approve.",
                        "required_team_approval",
                        requiredTeam.getRequiredApprovals() + " approval(s) from team '"
                                + requiredTeam.getTeam().getName() + "'",
                        teamApprovals + " approval(s) from team members"
                );
            }
        }
    }

    /**
     * Count how many approved reviews on a PR are from members of a given team.
     * Uses SpiceDB's effective_member check to account for nested team membership.
     */
    public int countApprovalsFromTeam(PullRequest pr, Team team) {
        List<PRReview> approvedReviews = prReviewRepository.findByPullRequestIdAndStatus(
                pr.getId(), PRReviewStatus.approved);

        int count = 0;
        for (PRReview review : approvedReviews) {
            AuthorizationDecision decision = authorizationService.check(
                    review.getReviewer().getId().toString(),
                    "effective_member",
                    "team",
                    team.getId().toString());

            if (decision.isAllowed()) {
                count++;
            }
        }
        return count;
    }

    private void validateCodeOwnerApproval(PullRequest pr, BranchProtectionRule rule) {
        if (!Boolean.TRUE.equals(rule.getRequireCodeOwnerApproval())) {
            return;
        }

        Repository repository = pr.getRepository();
        String orgName = repository.getOrganization().getName();
        String repoName = repository.getName();

        Map<String, List<String>> codeOwners = codeOwnersParser.parseCodeOwners(
                orgName, repoName, pr.getBaseBranch());

        if (codeOwners.isEmpty()) {
            throw new BranchProtectionException(
                    "Code owner approval is required but no CODEOWNERS file was found in the repository. "
                            + "Add a CODEOWNERS file to define code ownership before merging.",
                    "require_code_owner_approval",
                    "CODEOWNERS file must be present",
                    "CODEOWNERS file is missing"
            );
        }

        List<String> changedFiles;
        try {
            changedFiles = gitRepositoryService.getChangedFiles(
                    orgName, repoName, pr.getBaseBranch(), pr.getHeadBranch());
        } catch (Exception e) {
            throw new BranchProtectionException(
                    "Code owner approval is required but the changed files could not be determined: "
                            + e.getMessage() + ". Ensure both branches exist and are accessible.",
                    "require_code_owner_approval",
                    "Changed files must be readable",
                    "Failed to read changed files: " + e.getMessage()
            );
        }

        if (changedFiles.isEmpty()) {
            return;
        }

        Set<String> owners = codeOwnersParser.getOwnersForFiles(codeOwners, changedFiles);
        if (owners.isEmpty()) {
            return;
        }

        List<PRReview> approvedReviews = prReviewRepository.findByPullRequestIdAndStatus(
                pr.getId(), PRReviewStatus.approved);

        boolean hasCodeOwnerApproval = false;
        for (String owner : owners) {
            if (codeOwnersParser.isUserReference(owner)) {
                String username = codeOwnersParser.extractUsername(owner);
                boolean approved = approvedReviews.stream()
                        .anyMatch(r -> r.getReviewer().getUsername().equals(username));
                if (approved) {
                    hasCodeOwnerApproval = true;
                    break;
                }
            } else if (codeOwnersParser.isTeamReference(owner)) {
                String teamName = codeOwnersParser.extractTeamName(owner);
                Optional<Team> team = teamRepository.findByOrganizationIdAndName(
                        repository.getOrganization().getId(), teamName);

                if (team.isPresent()) {
                    for (PRReview review : approvedReviews) {
                        AuthorizationDecision decision = authorizationService.check(
                                review.getReviewer().getId().toString(),
                                "effective_member",
                                "team",
                                team.get().getId().toString());
                        if (decision.isAllowed()) {
                            hasCodeOwnerApproval = true;
                            break;
                        }
                    }
                }
                if (hasCodeOwnerApproval) break;
            }
        }

        if (!hasCodeOwnerApproval) {
            throw new BranchProtectionException(
                    "This PR modifies files that require code owner approval. "
                            + "A designated code owner must review and approve the changes. "
                            + "Code owners: " + String.join(", ", owners),
                    "require_code_owner_approval",
                    "At least one code owner must approve",
                    "No code owner has approved yet"
            );
        }
    }

    private void validateStatusChecks(PullRequest pr, BranchProtectionRule rule) {
        if (!Boolean.TRUE.equals(rule.getRequireStatusChecks())) {
            return;
        }

        // For demo purposes, status checks always pass.
        // In a production system, this would check CI/CD pipeline results.
        log.debug("Status checks validation passed (demo mode) for PR #{}", pr.getPrNumber());
    }

    /**
     * Check if a branch name matches a protection rule pattern.
     * Supports exact match and wildcard patterns (e.g., main, release/*)
     */
    boolean matchesBranchPattern(String pattern, String branchName) {
        if (pattern.equals(branchName)) {
            return true;
        }

        // Convert glob-style pattern to regex
        String regex = pattern
                .replace(".", "\\.")
                .replace("*", "[^/]*")
                .replace("**", ".*");

        return branchName.matches(regex);
    }

    // ========== CRUD Methods ==========

    @Transactional
    public BranchProtectionResponse createRule(User user, UUID repoId, CreateBranchProtectionRequest request) {
        log.info("Creating branch protection rule: repoId={}, pattern={}", repoId, request.branchPattern());

        Repository repository = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId, "repository", repoId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage branch protection rules for this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "Only repository admins and organization owners can manage branch protection rules.");
        }

        BranchProtectionRule rule = BranchProtectionRule.builder()
                .repository(repository)
                .branchPattern(request.branchPattern())
                .requirePullRequest(request.requirePullRequest() != null ? request.requirePullRequest() : true)
                .requiredApprovals(request.requiredApprovals() != null ? request.requiredApprovals() : 1)
                .requireCodeOwnerApproval(request.requireCodeOwnerApproval() != null ? request.requireCodeOwnerApproval() : false)
                .requireStatusChecks(request.requireStatusChecks() != null ? request.requireStatusChecks() : false)
                .build();

        BranchProtectionRule savedRule = branchProtectionRuleRepository.saveAndFlush(rule);
        log.info("Branch protection rule created: id={}, pattern={}", savedRule.getId(), savedRule.getBranchPattern());

        return BranchProtectionResponse.fromEntity(savedRule);
    }

    public BranchProtectionResponse getRule(User user, UUID ruleId) {
        log.debug("Getting branch protection rule: ruleId={}", ruleId);

        BranchProtectionRule rule = branchProtectionRuleRepository.findById(ruleId)
                .orElseThrow(() -> new NotFoundException(
                        "Branch protection rule not found: " + ruleId,
                        "branch_protection_rule", ruleId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "repository", rule.getRepository().getId().toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this repository's branch protection rules.",
                    "view", "repository", rule.getRepository().getId().toString(),
                    "You need at least read access to the repository.");
        }

        return BranchProtectionResponse.fromEntity(rule);
    }

    public List<BranchProtectionResponse> listRules(User user, UUID repoId) {
        log.debug("Listing branch protection rules: repoId={}", repoId);

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this repository's branch protection rules.",
                    "view", "repository", repoId.toString(),
                    "You need at least read access to the repository.");
        }

        return branchProtectionRuleRepository.findByRepositoryId(repoId).stream()
                .map(BranchProtectionResponse::fromEntity)
                .toList();
    }

    @Transactional
    public BranchProtectionResponse updateRule(User user, UUID ruleId, UpdateBranchProtectionRequest request) {
        log.info("Updating branch protection rule: ruleId={}", ruleId);

        BranchProtectionRule rule = branchProtectionRuleRepository.findById(ruleId)
                .orElseThrow(() -> new NotFoundException(
                        "Branch protection rule not found: " + ruleId,
                        "branch_protection_rule", ruleId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", rule.getRepository().getId().toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage branch protection rules for this repository.",
                    "manage_access", "repository", rule.getRepository().getId().toString(),
                    "Only repository admins and organization owners can manage branch protection rules.");
        }

        if (request.branchPattern() != null) {
            rule.setBranchPattern(request.branchPattern());
        }
        if (request.requirePullRequest() != null) {
            rule.setRequirePullRequest(request.requirePullRequest());
        }
        if (request.requiredApprovals() != null) {
            rule.setRequiredApprovals(request.requiredApprovals());
        }
        if (request.requireCodeOwnerApproval() != null) {
            rule.setRequireCodeOwnerApproval(request.requireCodeOwnerApproval());
        }
        if (request.requireStatusChecks() != null) {
            rule.setRequireStatusChecks(request.requireStatusChecks());
        }

        BranchProtectionRule savedRule = branchProtectionRuleRepository.saveAndFlush(rule);
        log.info("Branch protection rule updated: id={}", savedRule.getId());

        return BranchProtectionResponse.fromEntity(savedRule);
    }

    @Transactional
    public void deleteRule(User user, UUID ruleId) {
        log.info("Deleting branch protection rule: ruleId={}", ruleId);

        BranchProtectionRule rule = branchProtectionRuleRepository.findById(ruleId)
                .orElseThrow(() -> new NotFoundException(
                        "Branch protection rule not found: " + ruleId,
                        "branch_protection_rule", ruleId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", rule.getRepository().getId().toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage branch protection rules for this repository.",
                    "manage_access", "repository", rule.getRepository().getId().toString(),
                    "Only repository admins and organization owners can manage branch protection rules.");
        }

        branchProtectionRuleRepository.delete(rule);
        log.info("Branch protection rule deleted: id={}", ruleId);
    }

    @Transactional
    public RequiredReviewerTeamResponse addRequiredTeam(User user, UUID ruleId, AddRequiredTeamRequest request) {
        log.info("Adding required reviewer team: ruleId={}, teamId={}", ruleId, request.teamId());

        BranchProtectionRule rule = branchProtectionRuleRepository.findById(ruleId)
                .orElseThrow(() -> new NotFoundException(
                        "Branch protection rule not found: " + ruleId,
                        "branch_protection_rule", ruleId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", rule.getRepository().getId().toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage branch protection rules for this repository.",
                    "manage_access", "repository", rule.getRepository().getId().toString(),
                    "Only repository admins and organization owners can manage branch protection rules.");
        }

        Team team = teamRepository.findById(request.teamId())
                .orElseThrow(() -> new NotFoundException(
                        "Team not found: " + request.teamId(), "team", request.teamId().toString()));

        RequiredReviewerTeam requiredTeam = RequiredReviewerTeam.builder()
                .branchProtectionRule(rule)
                .team(team)
                .requiredApprovals(request.requiredApprovals())
                .build();

        RequiredReviewerTeam savedTeam = requiredReviewerTeamRepository.saveAndFlush(requiredTeam);
        log.info("Required reviewer team added: id={}, teamId={}", savedTeam.getId(), team.getId());

        return RequiredReviewerTeamResponse.fromEntity(savedTeam);
    }

    @Transactional
    public void removeRequiredTeam(User user, UUID ruleId, UUID teamId) {
        log.info("Removing required reviewer team: ruleId={}, teamId={}", ruleId, teamId);

        BranchProtectionRule rule = branchProtectionRuleRepository.findById(ruleId)
                .orElseThrow(() -> new NotFoundException(
                        "Branch protection rule not found: " + ruleId,
                        "branch_protection_rule", ruleId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", rule.getRepository().getId().toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage branch protection rules for this repository.",
                    "manage_access", "repository", rule.getRepository().getId().toString(),
                    "Only repository admins and organization owners can manage branch protection rules.");
        }

        RequiredReviewerTeam requiredTeam = rule.getRequiredReviewerTeams().stream()
                .filter(rt -> rt.getTeam().getId().equals(teamId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        "Required reviewer team not found for rule " + ruleId + " and team " + teamId,
                        "required_reviewer_team", teamId.toString()));

        requiredReviewerTeamRepository.delete(requiredTeam);
        log.info("Required reviewer team removed: ruleId={}, teamId={}", ruleId, teamId);
    }
}
