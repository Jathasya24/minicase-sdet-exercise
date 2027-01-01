package com.theragenx.minicase.cases.application;

import java.util.function.Supplier;

/** Runs one request's work. What it writes is kept only if all of it succeeds. */
public interface UnitOfWork {

    <T> T run(Supplier<T> work);
}
