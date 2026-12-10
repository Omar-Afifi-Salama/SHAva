package com.framework.data;

/**
 * Mongoose-style save hooks: beforeSave/afterSave, empty defaults.
 */
public interface SaveHook {

    default void beforeSave() {}

    default void afterSave() {}
}
