package com.gitty.git.git;

import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.transport.PreUploadHook;
import org.eclipse.jgit.transport.ServiceMayNotContinueException;
import org.eclipse.jgit.transport.UploadPack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;

public class LoggingPreUploadHook implements PreUploadHook {

    private static final Logger log = LoggerFactory.getLogger(LoggingPreUploadHook.class);

    private final User user;
    private final String repositoryId;
    private final AuthorizationService authorizationService;

    public LoggingPreUploadHook(User user, String repositoryId, AuthorizationService authorizationService) {
        this.user = user;
        this.repositoryId = repositoryId;
        this.authorizationService = authorizationService;
    }

    @Override
    public void onBeginNegotiateRound(UploadPack up, Collection<? extends ObjectId> wants, int cntOffered)
            throws ServiceMayNotContinueException {
        log.debug("Clone/fetch negotiation started: user={}, repoId={}, wants={}, offered={}",
                user.getUsername(), repositoryId, wants.size(), cntOffered);

        checkPullPermission();
    }

    @Override
    public void onEndNegotiateRound(UploadPack up, Collection<? extends ObjectId> wants, int cntCommon,
                                    int cntNotFound, boolean ready) throws ServiceMayNotContinueException {
        log.debug("Clone/fetch negotiation round ended: user={}, repoId={}, wants={}, common={}, notFound={}, ready={}",
                user.getUsername(), repositoryId, wants.size(), cntCommon, cntNotFound, ready);
    }

    @Override
    public void onSendPack(UploadPack up, Collection<? extends ObjectId> wants, Collection<? extends ObjectId> haves)
            throws ServiceMayNotContinueException {
        log.info("Sending pack data: user={}, repoId={}, wants={}, haves={}",
                user.getUsername(), repositoryId, wants.size(), haves.size());
    }

    private void checkPullPermission() throws ServiceMayNotContinueException {
        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "pull", "repository", repositoryId);

        if (!decision.isAllowed()) {
            String message = new GitPermissionException(decision).getGitClientMessage();
            log.warn("Pull permission denied in hook: user={}, repoId={}, reason={}",
                    user.getUsername(), repositoryId, decision.getDenialReason());
            throw new ServiceMayNotContinueException(message);
        }
    }
}
