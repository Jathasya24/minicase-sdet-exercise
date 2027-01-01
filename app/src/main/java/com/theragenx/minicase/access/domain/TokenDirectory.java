package com.theragenx.minicase.access.domain;

import java.util.Optional;

/** Knows which bearer token belongs to which role. */
public interface TokenDirectory {

    Optional<Role> roleFor(String token);
}
