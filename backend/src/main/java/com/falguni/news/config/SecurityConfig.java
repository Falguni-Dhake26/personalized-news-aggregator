package com.falguni.news.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain security(HttpSecurity http, TokenVerifier verifier) throws Exception {
        // CSRF protection is for cookie logins. This API uses a token in a header, so it is not needed.
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // The web pages themselves are public. The data behind /api needs a login.
                        .requestMatchers("/", "/index.html", "/favicon.svg", "/css/**", "/js/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new LoginFilter(verifier), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Firebase does the login, so this app has no password login of its own. */
    @Bean
    UserDetailsService noPasswordLogin() {
        return name -> {
            throw new UsernameNotFoundException("Use Firebase login");
        };
    }
}
