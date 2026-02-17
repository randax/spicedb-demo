package com.gitty.git.config;

import com.gitty.git.spicedb.interceptor.DebugInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final DebugInterceptor debugInterceptor;

    public WebConfig(DebugInterceptor debugInterceptor) {
        this.debugInterceptor = debugInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(debugInterceptor);
    }
}
