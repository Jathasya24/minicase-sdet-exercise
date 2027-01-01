package com.theragenx.minicase.access.application;

import com.theragenx.minicase.access.domain.Role;
import com.theragenx.minicase.access.domain.TokenDirectory;
import com.theragenx.minicase.shared.error.AccessDeniedException;
import com.theragenx.minicase.shared.error.AuthenticationException;
import org.springframework.stereotype.Service;

/** Bearer-token login with two roles. */
@Service
public class AccessControl {

    private static final String PREFIX = "Bearer ";

    private final TokenDirectory tokens;

    AccessControl(TokenDirectory tokens) {
        this.tokens = tokens;
    }

    /** The role of the caller. Any known token passes. */
    public Role currentRole(String authorization) {
        if (authorization == null || !authorization.startsWith(PREFIX)) {
            throw new AuthenticationException("Missing or invalid token");
        }
        return tokens.roleFor(authorization.substring(PREFIX.length()).strip())
                .orElseThrow(() -> new AuthenticationException("Missing or invalid token"));
    }

    /** The role of the caller, who must be a reviewer. */
    public Role requireReviewer(String authorization) {
        Role role = currentRole(authorization);
        if (role != Role.REVIEWER) {
            throw new AccessDeniedException("This action needs the reviewer role");
        }
        return role;
    }
}
