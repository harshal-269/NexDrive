
package com.hdev.Storage_Service.config;

import com.hdev.Storage_Service.security.InternalAuthFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterRegistrationConfig {

    @Bean
    public FilterRegistrationBean<InternalAuthFilter>
    internalAuthFilterRegistration(InternalAuthFilter filter) {

        FilterRegistrationBean<InternalAuthFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }
}
