
package com.hdev.Storage_Service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ActuatorSecurityConfig {

    @Bean
    public PasswordEncoder actuatorPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService actuatorUserDetailsService(
            @Value("${nexdrive.monitor.username}") String username,
            @Value("${nexdrive.monitor.password}") String password,
            PasswordEncoder actuatorPasswordEncoder) {

        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Actuator monitoring credentials are not configured"
            );
        }

        return new InMemoryUserDetailsManager(
                User.withUsername(username)
                        .password(actuatorPasswordEncoder.encode(password))
                        .roles("ACTUATOR")
                        .build()
        );
    }

    @Bean
    public DaoAuthenticationProvider actuatorAuthenticationProvider(
            UserDetailsService actuatorUserDetailsService,
            PasswordEncoder actuatorPasswordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(actuatorUserDetailsService);

        provider.setPasswordEncoder(actuatorPasswordEncoder);

        return provider;
    }

    @Bean
    @Order(1)
    public SecurityFilterChain actuatorSecurityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider actuatorAuthenticationProvider
    ) throws Exception {

        return http
                .securityMatcher("/actuator/**")
                .csrf(csrf -> csrf.disable())
                .authenticationProvider(actuatorAuthenticationProvider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
