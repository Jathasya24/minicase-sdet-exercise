package com.theragenx.minicase.access.domain;

/** What a signed-in caller may do. */
public enum Role {
    /** Reads and writes cases. */
    REVIEWER,
    /** Reads cases only. */
    READER
}
