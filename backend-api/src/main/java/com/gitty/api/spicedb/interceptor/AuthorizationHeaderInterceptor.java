package com.gitty.api.spicedb.interceptor;

import com.gitty.api.spicedb.context.AuthorizationContext;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
public class AuthorizationHeaderInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationHeaderInterceptor.class);

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
        AuthorizationDecision lastCheck = AuthorizationContext.getLastCheck();
        if (lastCheck == null) {
            return;
        }

        response.setHeader("X-SpiceDB-Check", lastCheck.getCheckDescription());
        response.setHeader("X-SpiceDB-Result", lastCheck.isAllowed() ? "allowed" : "denied");
        response.setHeader("X-SpiceDB-Reason", lastCheck.getReason());
        response.setHeader("X-SpiceDB-Duration-Ms", String.valueOf(lastCheck.getDurationMs()));

        log.debug("Authorization headers added: check={}, result={}, duration={}ms",
                lastCheck.getCheckDescription(),
                lastCheck.isAllowed() ? "allowed" : "denied",
                lastCheck.getDurationMs());
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthorizationContext.clear();
    }
}
