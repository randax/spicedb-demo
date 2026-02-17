package com.gitty.git.git;

import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.security.SecurityContextHelper;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.UploadPack;
import org.eclipse.jgit.transport.resolver.ServiceNotAuthorizedException;
import org.eclipse.jgit.transport.resolver.ServiceNotEnabledException;
import org.eclipse.jgit.transport.resolver.UploadPackFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AuthorizingUploadPackFactory implements UploadPackFactory<HttpServletRequest> {

    private static final Logger log = LoggerFactory.getLogger(AuthorizingUploadPackFactory.class);

    private final AuthorizationService authorizationService;

    public AuthorizingUploadPackFactory(AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @Override
    public UploadPack create(HttpServletRequest req, Repository repo)
            throws ServiceNotEnabledException, ServiceNotAuthorizedException {
        User user = SecurityContextHelper.getCurrentUser();
        String repoId = (String) req.getAttribute("gitty.repoId");

        log.debug("Checking pull permission: user={}, repoId={}", user.getUsername(), repoId);

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "pull", "repository", repoId);

        if (!decision.isAllowed()) {
            log.warn("Pull permission denied: user={}, repoId={}, reason={}",
                    user.getUsername(), repoId, decision.getDenialReason());
            throw new ServiceNotAuthorizedException(
                    new GitPermissionException(decision).getGitClientMessage());
        }

        log.info("Pull permission granted: user={}, repoId={}", user.getUsername(), repoId);

        UploadPack uploadPack = new UploadPack(repo);
        uploadPack.setPreUploadHook(new LoggingPreUploadHook(user, repoId, authorizationService));

        return uploadPack;
    }
}
