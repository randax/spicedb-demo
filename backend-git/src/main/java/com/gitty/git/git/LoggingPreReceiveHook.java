package com.gitty.git.git;

import com.gitty.git.entity.BranchProtectionRule;
import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.repository.BranchProtectionRuleRepository;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.transport.PreReceiveHook;
import org.eclipse.jgit.transport.ReceiveCommand;
import org.eclipse.jgit.transport.ReceivePack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class LoggingPreReceiveHook implements PreReceiveHook {

    private static final Logger log = LoggerFactory.getLogger(LoggingPreReceiveHook.class);

    private final User user;
    private final String repositoryId;
    private final AuthorizationService authorizationService;
    private final BranchProtectionRuleRepository branchProtectionRuleRepository;

    public LoggingPreReceiveHook(User user, String repositoryId,
                                  AuthorizationService authorizationService,
                                  BranchProtectionRuleRepository branchProtectionRuleRepository) {
        this.user = user;
        this.repositoryId = repositoryId;
        this.authorizationService = authorizationService;
        this.branchProtectionRuleRepository = branchProtectionRuleRepository;
    }

    @Override
    public void onPreReceive(ReceivePack rp, Collection<ReceiveCommand> commands) {
        log.info("Push received: user={}, repoId={}, commands={}", user.getUsername(), repositoryId, commands.size());

        List<BranchProtectionRule> protectionRules = branchProtectionRuleRepository
                .findByRepositoryId(UUID.fromString(repositoryId));

        for (ReceiveCommand cmd : commands) {
            log.info("Push command: user={}, repoId={}, type={}, ref={}, old={}, new={}",
                    user.getUsername(), repositoryId, cmd.getType(), cmd.getRefName(),
                    cmd.getOldId().abbreviate(8).name(), cmd.getNewId().abbreviate(8).name());

            if (!cmd.getRefName().startsWith(Constants.R_HEADS)) {
                continue;
            }

            String branchName = cmd.getRefName().substring(Constants.R_HEADS.length());

            BranchProtectionRule matchingRule = findMatchingRule(protectionRules, branchName);
            if (matchingRule == null) {
                log.debug("No branch protection rule for branch={}, repo-level push already authorized", branchName);
                continue;
            }

            boolean isDeletion = cmd.getNewId().equals(ObjectId.zeroId());
            String permission = isDeletion ? "delete_restricted" : "push_restricted";
            String branchResourceId = matchingRule.getId().toString();

            log.debug("Checking branch protection: user={}, permission={}, branch={}, ruleId={}",
                    user.getUsername(), permission, branchName, branchResourceId);

            AuthorizationDecision decision = authorizationService.check(
                    user.getId().toString(), permission, "branch", branchResourceId);

            if (!decision.isAllowed()) {
                String message = new GitPermissionException(decision).getGitClientMessage();
                log.warn("Branch protection denied: user={}, branch={}, permission={}, reason={}",
                        user.getUsername(), branchName, permission, decision.getDenialReason());
                cmd.setResult(ReceiveCommand.Result.REJECTED_OTHER_REASON, message);
                rp.sendError("Permission denied: cannot " + (isDeletion ? "delete" : "push to")
                        + " protected branch '" + branchName + "'");
            }
        }
    }

    private BranchProtectionRule findMatchingRule(List<BranchProtectionRule> rules, String branchName) {
        for (BranchProtectionRule rule : rules) {
            if (matchesBranchPattern(rule.getBranchPattern(), branchName)) {
                return rule;
            }
        }
        return null;
    }

    private boolean matchesBranchPattern(String pattern, String branchName) {
        if (pattern.equals(branchName)) {
            return true;
        }
        if (pattern.endsWith("/*")) {
            String prefix = pattern.substring(0, pattern.length() - 1);
            return branchName.startsWith(prefix);
        }
        if (pattern.equals("*")) {
            return true;
        }
        return false;
    }
}
