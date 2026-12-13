package com.framework.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Table;
import org.junit.jupiter.api.Test;

class EntityMetaTest {

    static class NoIdEntity {
        String name;
    }

    static class ValidEntity {
        @Id
        int id;
        String fullName;
        int age;
    }

    @Table("custom_table")
    static class AnnotatedEntity {
        @Id
        long id;
    }

    @Test
    void tableNameDefaultsToSnakeCaseClassName() {
        EntityMeta meta = EntityMeta.of(ValidEntity.class);
        assertEquals("valid_entity", meta.tableName());
    }

    @Test
    void tableAnnotationOverridesTheName() {
        EntityMeta meta = EntityMeta.of(AnnotatedEntity.class);
        assertEquals("custom_table", meta.tableName());
    }

    @Test
    void findsTheIdFieldAndRegularFields() {
        EntityMeta meta = EntityMeta.of(ValidEntity.class);

        assertEquals("id", meta.idField().columnName());
        assertEquals(2, meta.regularFields().size());
        assertEquals(3, meta.allFields().size());
    }

    @Test
    void missingIdAnnotationFailsAtStartup() {
        assertThrows(DatabaseException.class, () -> EntityMeta.of(NoIdEntity.class));
    }

    @Test
    void readsAndWritesIdValues() {
        EntityMeta meta = EntityMeta.of(ValidEntity.class);
        ValidEntity entity = new ValidEntity();

        meta.setIdValue(entity, 7);
        assertEquals(7, meta.getIdValue(entity));
    }
}
