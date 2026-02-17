package com.gitty.git.git;

import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.repository.BranchProtectionRuleRepository;
import com.gitty.git.security.SecurityContextHelper;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.ReceivePack;
import org.eclipse.jgit.transport.resolver.ReceivePackFactory;
import org.eclipse.jgit.transport.resolver.ServiceNotAuthorizedException;
import org.eclipse.jgit.transport.resolver.ServiceNotEnabledException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AuthorizingReceivePackFactory implements ReceivePackFactory<HttpServletRequest> {

    private static final Logger log = LoggerFactory.getLogger(AuthorizingReceivePackFactory.class);

    private final AuthorizationService authorizationService;
    private final BranchProtectionRuleRepository branchProtectionRuleRepository;

    public AuthorizingReceivePackFactory(AuthorizationService authorizationService,
                                         BranchProtectionRuleRepository branchProtectionRuleRepository) {
        this.authorizationService = authorizationService;
        this.branchProtectionRuleRepository = branchProtectionRuleRepository;
    }

    @Override
    public ReceivePack create(HttpServletRequest req, Repository repo)
            throws ServiceNotEnabledException, ServiceNotAuthorizedException {
        User user = SecurityContextHelper.getCurrentUser();
        String repoId = (String) req.getAttribute("gitty.repoId");

        log.debug("Checking push permission: user={}, repoId={}", user.getUsername(), repoId);

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "push", "repository", repoId);

        if (!decision.isAllowed()) {
            log.warn("Push permission denied: user={}, repoId={}, reason={}",
                    user.getUsername(), repoId, decision.getDenialReason());
            throw new ServiceNotAuthorizedException(
                    new GitPermissionException(decision).getGitClientMessage());
        }

        log.info("Push permission granted: user={}, repoId={}", user.getUsername(), repoId);

        ReceivePack receivePack = new ReceivePack(repo);
        receivePack.setPreReceiveHook(new LoggingPreReceiveHook(user, repoId,
                authorizationService, branchProtectionRuleRepository));

        return receivePack;
    }
}
