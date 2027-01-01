package com.theragenx.minicase.access.infrastructure;

import com.theragenx.minicase.access.domain.Role;
import com.theragenx.minicase.access.domain.TokenDirectory;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** The two fictional demo tokens of the sandbox. */
@Component
class DemoTokenDirectory implements TokenDirectory {

    private static final Map<String, Role> TOKENS = Map.of(
            "reviewer-token-7f3a", Role.REVIEWER,
            "reader-token-2c9d", Role.READER);

    @Override
    public Optional<Role> roleFor(String token) {
        return Optional.ofNullable(TOKENS.get(token));
    }
}
