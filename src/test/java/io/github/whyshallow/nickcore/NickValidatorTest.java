package io.github.whyshallow.nickcore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class NickValidatorTest {
    @Test
    void normalizesWhitespaceAndCountsVisibleCharacters() {
        YamlConfiguration config = config();
        config.set("nickname.maximum-length", 7);
        NickValidator validator = new NickValidator(config);

        NickValidator.Result result = validator.validate("  &aThe   Fox  ", false, true);

        assertEquals(NickValidator.Status.VALID, result.status());
        assertEquals("&aThe Fox", result.nickname());
    }

    @Test
    void rejectsColorFormattingWithoutPermissionAndSectionCodes() {
        NickValidator validator = new NickValidator(config());

        assertEquals(
                NickValidator.Status.COLOR_PERMISSION_REQUIRED,
                validator.validate("&aFox", false, false).status()
        );
        assertEquals(
                NickValidator.Status.INVALID,
                validator.validate("§cFox", false, true).status()
        );
    }

    @Test
    void rejectsForbiddenTextAndWhitespaceOnlyNames() {
        YamlConfiguration config = config();
        config.set("nickname.forbidden-words", java.util.List.of("admin"));
        NickValidator validator = new NickValidator(config);

        assertEquals(NickValidator.Status.INVALID, validator.validate("AdminGuy", false, false).status());
        assertEquals(NickValidator.Status.EMPTY, validator.validate("   ", false, false).status());
    }

    @Test
    void bypassStillRejectsEmptyNames() {
        NickValidator validator = new NickValidator(config());

        assertEquals(NickValidator.Status.VALID, validator.validate("Fancy!", true, false).status());
        assertEquals(NickValidator.Status.EMPTY, validator.validate(" ", true, false).status());
    }

    private static YamlConfiguration config() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("nickname.minimum-length", 1);
        config.set("nickname.maximum-length", 32);
        config.set("nickname.allowed-characters", "^[A-Za-z0-9 _-]+$");
        config.set("nickname.forbidden-characters", "");
        config.set("nickname.forbidden-words", java.util.List.of());
        config.set("nickname.spaces-enabled", true);
        config.set("nickname.color-formatting-enabled", true);
        return config;
    }
}
