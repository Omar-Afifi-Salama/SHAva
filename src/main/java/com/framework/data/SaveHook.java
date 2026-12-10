package com.framework.data;

/**
 * Optional lifecycle callbacks for entities — the Mongoose-style save hooks.
 * Implement on a model class; Database.save invokes beforeSave() before the
 * INSERT/UPDATE and afterSave() after it. Both have empty defaults, so any
 * subset can be overridden.
 */
public interface SaveHook {

    default void beforeSave() {}

    default void afterSave() {}
}
