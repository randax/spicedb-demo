package com.gitty.git.git;

import com.gitty.git.repository.OrganizationRepository;
import com.gitty.git.repository.RepositoryRepository;
import com.gitty.git.service.GitRepositoryService;
import jakarta.servlet.http.HttpServletRequest;
import org.eclipse.jgit.errors.RepositoryNotFoundException;
import org.eclipse.jgit.lib.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class RepositoryResolver implements org.eclipse.jgit.transport.resolver.RepositoryResolver<HttpServletRequest> {

    private static final Logger log = LoggerFactory.getLogger(RepositoryResolver.class);

    private final GitRepositoryService gitRepositoryService;
    private final RepositoryRepository repositoryRepository;
    private final OrganizationRepository organizationRepository;

    public RepositoryResolver(GitRepositoryService gitRepositoryService,
                              RepositoryRepository repositoryRepository,
                              OrganizationRepository organizationRepository) {
        this.gitRepositoryService = gitRepositoryService;
        this.repositoryRepository = repositoryRepository;
        this.organizationRepository = organizationRepository;
    }

    @Override
    public Repository open(HttpServletRequest req, String name) throws RepositoryNotFoundException {
        log.debug("Resolving repository: name={}, uri={}", name, req.getRequestURI());

        String[] parsed = GitPathResolver.parseRepositoryPath("/" + name);
        if (parsed == null) {
            log.warn("Failed to parse repository path: {}", name);
            throw new RepositoryNotFoundException(name);
        }

        String orgName = parsed[0];
        String repoName = parsed[1];

        // Verify the organization and repository exist in the database
        var org = organizationRepository.findByName(orgName).orElse(null);
        if (org == null) {
            log.warn("Organization not found: {}", orgName);
            throw new RepositoryNotFoundException(name);
        }

        var dbRepo = repositoryRepository.findByOrganizationIdAndName(org.getId(), repoName).orElse(null);
        if (dbRepo == null) {
            log.warn("Repository not found in database: {}/{}", orgName, repoName);
            throw new RepositoryNotFoundException(name);
        }

        // Store repository info in request attributes for later use by pack factories
        req.setAttribute("gitty.orgName", orgName);
        req.setAttribute("gitty.repoName", repoName);
        req.setAttribute("gitty.repoId", dbRepo.getId().toString());

        try {
            Repository repository = gitRepositoryService.openRepository(orgName, repoName);
            log.debug("Repository resolved: {}/{}, dbId={}", orgName, repoName, dbRepo.getId());
            return repository;
        } catch (Exception e) {
            log.error("Failed to open git repository: {}/{}", orgName, repoName, e);
            throw new RepositoryNotFoundException(name);
        }
    }
}
