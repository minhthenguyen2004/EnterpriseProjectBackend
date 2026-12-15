package com.example.EnterpriseProject.security;

import com.example.EnterpriseProject.entity.Permission;
import com.example.EnterpriseProject.repository.PermissionRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.List;
import java.util.function.Supplier;

@Component
public class DynamicAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    @Autowired
    private PermissionRepository permissionRepository;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public AuthorizationDecision authorize(Supplier<? extends Authentication> authenticationSupplier, RequestAuthorizationContext context) {
        Authentication authentication = authenticationSupplier.get();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return new AuthorizationDecision(false);
        }

        // ROLE_SUPER_ADMIN có toàn quyền
        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> "ROLE_SUPER_ADMIN".equals(auth) || "ROLE_ADMIN".equals(auth));
        if (isAdmin) {
            return new AuthorizationDecision(true);
        }

        HttpServletRequest request = context.getRequest();
        String method = request.getMethod();
        String path = request.getRequestURI();

        List<Permission> mappedPermissions = permissionRepository.findAllByUrlPatternIsNotNull();
        List<Permission> matched = mappedPermissions.stream()
                .filter(p -> (p.getHttpMethod() == null || p.getHttpMethod().isBlank() || p.getHttpMethod().equalsIgnoreCase(method)))
                .filter(p -> pathMatcher.match(p.getUrlPattern(), path))
                .toList();

        // Nếu endpoint chưa được khai báo mapping trong DB, cho phép user đã đăng nhập truy cập
        if (matched.isEmpty()) {
            return new AuthorizationDecision(true);
        }

        boolean hasPermission = matched.stream().anyMatch(p ->
                authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .anyMatch(auth -> auth.equals(p.getCode()))
        );

        return new AuthorizationDecision(hasPermission);
    }
}

