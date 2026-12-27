package com.falguni.news.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Runs before every request. Reads "Authorization: Bearer token" and logs the user in for this request. */
public class LoginFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(LoginFilter.class);

    private final TokenVerifier verifier;

    public LoginFilter(TokenVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                TokenVerifier.LoginUser user = verifier.verify(header.substring(7));
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(user.uid(), user.email(), List.of()));
                SecurityContextHolder.setContext(context);
            } catch (Exception e) {
                // No login is set, so Spring Security answers 401.
                log.warn("Login token rejected: {}", e.getMessage());
            }
        }
        chain.doFilter(request, response);
    }
}
