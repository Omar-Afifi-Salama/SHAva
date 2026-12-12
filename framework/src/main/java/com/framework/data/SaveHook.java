package com.framework.data;

public interface SaveHook {
    default void beforeSave() {}

    default void afterSave() {}
}
