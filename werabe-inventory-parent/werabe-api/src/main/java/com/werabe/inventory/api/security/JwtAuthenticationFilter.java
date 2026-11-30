package com.werabe.inventory.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.parseClaims(token);
            String username = jwtService.extractUsername(claims);
            Integer userId = jwtService.extractUserId(claims);

            if (username != null && !username.isBlank() && userId != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                ApiUserPrincipal principal = new ApiUserPrincipal(
                        userId,
                        username,
                        jwtService.extractRoles(claims),
                        jwtService.extractPermissions(claims)
                );

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(principal, null, toAuthorities(principal));
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private List<GrantedAuthority> toAuthorities(ApiUserPrincipal principal) {
        Set<String> authorities = new LinkedHashSet<>();
        for (String role : principal.roles()) {
            authorities.add(role.startsWith("ROLE_") ? role : "ROLE_" + role);
        }
        for (String permission : principal.permissions()) {
            authorities.add(permission.startsWith("PERM_") ? permission : "PERM_" + permission);
        }
        List<GrantedAuthority> result = new ArrayList<>(authorities.size());
        authorities.forEach(authority -> result.add(new SimpleGrantedAuthority(authority)));
        return result;
    }
}
