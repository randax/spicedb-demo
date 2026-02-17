package com.gitty.git.spicedb.interceptor;

import com.gitty.git.spicedb.context.AuthorizationContext;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
public class DebugInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(DebugInterceptor.class);
    private static final String DEBUG_HEADER = "X-Debug-Mode";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String debugMode = request.getHeader(DEBUG_HEADER);
        if ("true".equalsIgnoreCase(debugMode)) {
            log.debug("Debug mode enabled for request: {} {}", request.getMethod(), request.getRequestURI());
        }
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
        String debugMode = request.getHeader(DEBUG_HEADER);
        if (!"true".equalsIgnoreCase(debugMode)) {
            return;
        }

        AuthorizationDecision lastCheck = AuthorizationContext.getLastCheck();
        if (lastCheck == null) {
            return;
        }

        response.setHeader("X-SpiceDB-Check", lastCheck.getCheckDescription());
        response.setHeader("X-SpiceDB-Result", lastCheck.isAllowed() ? "allowed" : "denied");
        response.setHeader("X-SpiceDB-Reason", lastCheck.getReason());
        response.setHeader("X-SpiceDB-Duration-Ms", String.valueOf(lastCheck.getDurationMs()));

        log.debug("Debug headers added: result={}, duration={}ms", lastCheck.isAllowed() ? "allowed" : "denied", lastCheck.getDurationMs());
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthorizationContext.clear();
    }
}
