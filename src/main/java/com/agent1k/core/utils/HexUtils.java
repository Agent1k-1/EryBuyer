package com.agent1k.core.utils;

import java.util.regex.Pattern;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.Nullable;

public final class HexUtils {
    private static final Pattern HEX = Pattern.compile("(?<![&§])#[A-Fa-f0-9]{6}");
    private static final LegacyComponentSerializer INPUT = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer OUTPUT = LegacyComponentSerializer.builder()
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private HexUtils() { }

    @Nullable
    public static String colorize(@Nullable String message) {
        if (message == null || message.isEmpty()) return message;
        String text = HEX.matcher(message.replace('§', '&')).replaceAll("&$0");
        return OUTPUT.serialize(INPUT.deserialize(text));
    }
}
