package io.github.whyshallow.nickcore;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.bukkit.configuration.file.FileConfiguration;

final class NickValidator {
    private static final Pattern COLOR_CODE = Pattern.compile(
            "(?i)&(?:[0-9a-fk-or]|x(?:&[0-9a-f]){6})"
    );
    private static final Pattern SECTION_CODE = Pattern.compile("(?i)§(?:[0-9a-fk-or]|x(?:§[0-9a-f]){6})");

    enum Status {
        VALID,
        EMPTY,
        TOO_SHORT,
        TOO_LONG,
        INVALID,
        COLOR_PERMISSION_REQUIRED
    }

    record Result(Status status, String nickname) {
    }

    private final int minimumLength;
    private final int maximumLength;
    private final Pattern allowedCharacters;
    private final String forbiddenCharacters;
    private final List<String> forbiddenWords;
    private final boolean spacesEnabled;
    private final boolean colorFormattingEnabled;

    NickValidator(FileConfiguration config) throws PatternSyntaxException {
        minimumLength = Math.max(0, config.getInt("nickname.minimum-length", 1));
        maximumLength = Math.max(0, config.getInt("nickname.maximum-length", 32));
        allowedCharacters = Pattern.compile(config.getString(
                "nickname.allowed-characters", "^[A-Za-z0-9 _-]+$"
        ));
        forbiddenCharacters = config.getString("nickname.forbidden-characters", "");
        forbiddenWords = config.getStringList("nickname.forbidden-words")
                .stream()
                .map(word -> word.toLowerCase(Locale.ROOT))
                .toList();
        spacesEnabled = config.getBoolean("nickname.spaces-enabled", true);
        colorFormattingEnabled = config.getBoolean("nickname.color-formatting-enabled", true);
    }

    Result validate(String input, boolean bypass, boolean hasColorPermission) {
        String nickname = input.strip().replaceAll("\\s+", " ");
        if (nickname.isEmpty() || containsSectionFormatting(nickname)) {
            return new Result(nickname.isEmpty() ? Status.EMPTY : Status.INVALID, nickname);
        }

        Matcher colorMatcher = COLOR_CODE.matcher(nickname);
        boolean usesColors = colorMatcher.find();
        if (usesColors && !colorFormattingEnabled) {
            return new Result(Status.INVALID, nickname);
        }
        if (usesColors && !hasColorPermission) {
            return new Result(Status.COLOR_PERMISSION_REQUIRED, nickname);
        }

        String plainText = COLOR_CODE.matcher(nickname).replaceAll("");
        if (plainText.isBlank()) {
            return new Result(Status.EMPTY, nickname);
        }
        if (bypass) {
            return new Result(Status.VALID, nickname);
        }
        if (!spacesEnabled && plainText.contains(" ")) {
            return new Result(Status.INVALID, nickname);
        }
        if (maximumLength < minimumLength) {
            return new Result(Status.INVALID, nickname);
        }

        int length = plainText.codePointCount(0, plainText.length());
        if (length < minimumLength) {
            return new Result(Status.TOO_SHORT, nickname);
        }
        if (length > maximumLength) {
            return new Result(Status.TOO_LONG, nickname);
        }
        if (!allowedCharacters.matcher(plainText).matches()
                || containsForbiddenCharacter(plainText)
                || containsForbiddenWord(plainText)) {
            return new Result(Status.INVALID, nickname);
        }
        return new Result(Status.VALID, nickname);
    }

    int minimumLength() {
        return minimumLength;
    }

    int maximumLength() {
        return maximumLength;
    }

    private boolean containsForbiddenCharacter(String text) {
        return text.codePoints().anyMatch(codePoint -> forbiddenCharacters.indexOf(codePoint) >= 0);
    }

    private boolean containsForbiddenWord(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        return forbiddenWords.stream().anyMatch(word -> !word.isEmpty() && normalized.contains(word));
    }

    private static boolean containsSectionFormatting(String text) {
        return text.indexOf('§') >= 0 || SECTION_CODE.matcher(text).find();
    }
}
