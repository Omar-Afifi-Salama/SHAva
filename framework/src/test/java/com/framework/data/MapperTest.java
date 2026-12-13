package com.framework.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Required;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MapperTest {

    static class Signup {
        @Id
        int id;
        @Required
        String username;
        @Required
        String password;
        int age;
        boolean active;
    }

    @Test
    void bindsFormValuesAndCoercesTypes() {
        Map<String, String> form = Map.of(
            "username", "omar",
            "password", "secret",
            "age", "21",
            "active", "on"
        );

        Signup signup = Mapper.bind(Signup.class, form);

        assertEquals("omar", signup.username);
        assertEquals("secret", signup.password);
        assertEquals(21, signup.age);
        assertTrue(signup.active);
    }

    @Test
    void readsFieldsByNameWhenColumnIsMissing() {
        Signup signup = Mapper.bind(Signup.class, Map.of("username", "george", "password", "pw"));

        assertEquals("george", signup.username);
        assertFalse(signup.active);
        assertEquals(0, signup.age);
    }

    @Test
    void missingRequiredFieldThrows() {
        Map<String, String> form = Map.of("username", "omar");

        Mapper.BindException ex = assertThrows(
            Mapper.BindException.class,
            () -> Mapper.bind(Signup.class, form)
        );

        assertEquals("Missing required field: password", ex.getMessage());
    }

    @Test
    void badNumberFormatThrows() {
        Map<String, String> form = Map.of(
            "username", "omar",
            "password", "secret",
            "age", "twenty"
        );

        assertThrows(Mapper.BindException.class, () -> Mapper.bind(Signup.class, form));
    }
}
