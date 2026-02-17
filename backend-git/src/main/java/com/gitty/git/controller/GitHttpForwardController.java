package com.gitty.git.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;

@Controller
public class GitHttpForwardController {

    /**
     * Preserve legacy clone URLs like /acme/repo.git while JGit is mounted at /repos/*.
     */
    @RequestMapping("/{org}/{repo}.git/**")
    public void forwardToGitServlet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String forwardPath = "/repos" + request.getRequestURI();
        RequestDispatcher dispatcher = request.getRequestDispatcher(forwardPath);
        dispatcher.forward(request, response);
    }
}
