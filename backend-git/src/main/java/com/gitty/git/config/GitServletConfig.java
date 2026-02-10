package com.gitty.git.config;

import com.gitty.git.git.AuthorizingReceivePackFactory;
import com.gitty.git.git.AuthorizingUploadPackFactory;
import com.gitty.git.git.RepositoryResolver;
import org.eclipse.jgit.http.server.GitServlet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GitServletConfig {

    private static final Logger log = LoggerFactory.getLogger(GitServletConfig.class);

    private final RepositoryResolver repositoryResolver;
    private final AuthorizingUploadPackFactory uploadPackFactory;
    private final AuthorizingReceivePackFactory receivePackFactory;

    public GitServletConfig(RepositoryResolver repositoryResolver,
                            AuthorizingUploadPackFactory uploadPackFactory,
                            AuthorizingReceivePackFactory receivePackFactory) {
        this.repositoryResolver = repositoryResolver;
        this.uploadPackFactory = uploadPackFactory;
        this.receivePackFactory = receivePackFactory;
    }

    @Bean
    public ServletRegistrationBean<GitServlet> gitServletRegistration() {
        log.info("Configuring JGit servlet for smart HTTP protocol");

        GitServlet gitServlet = new GitServlet();
        gitServlet.setRepositoryResolver(repositoryResolver);
        gitServlet.setUploadPackFactory(uploadPackFactory);
        gitServlet.setReceivePackFactory(receivePackFactory);

        ServletRegistrationBean<GitServlet> registration = new ServletRegistrationBean<>(gitServlet, "/*/*.git/*");
        registration.setLoadOnStartup(1);
        registration.setName("gitServlet");

        log.info("JGit servlet configured with URL pattern: /*/*.git/*");
        return registration;
    }
}
