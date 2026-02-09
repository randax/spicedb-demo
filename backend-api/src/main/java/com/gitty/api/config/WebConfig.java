package com.gitty.api.config;

import com.gitty.api.spicedb.interceptor.AuthorizationHeaderInterceptor;
import com.gitty.api.spicedb.interceptor.DebugInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final DebugInterceptor debugInterceptor;
    private final AuthorizationHeaderInterceptor authorizationHeaderInterceptor;

    public WebConfig(DebugInterceptor debugInterceptor,
                     AuthorizationHeaderInterceptor authorizationHeaderInterceptor) {
        this.debugInterceptor = debugInterceptor;
        this.authorizationHeaderInterceptor = authorizationHeaderInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authorizationHeaderInterceptor);
        registry.addInterceptor(debugInterceptor);
    }
}
