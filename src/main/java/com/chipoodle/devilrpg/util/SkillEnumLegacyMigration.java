package com.chipoodle.devilrpg.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Compatibilidad de NBT para el renombrado SUMMON_WISP_RANGER -> SUMMON_WISP_WORKER.
 *
 * Los mapas de la capability de skills se guardan con Java ObjectOutputStream; una clave enum
 * contiene el nombre de la constante. Los dos nombres miden 18 bytes ASCII, así que se puede
 * sustituir en el byte[] antes de deserializar sin tocar el resto del stream.
 */
public final class SkillEnumLegacyMigration {
    private static final byte[] OLD_NAME = "SUMMON_WISP_RANGER".getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] NEW_NAME = "SUMMON_WISP_WORKER".getBytes(StandardCharsets.ISO_8859_1);

    private SkillEnumLegacyMigration() {
    }

    public static byte[] migrate(byte[] data) {
        if (data == null || data.length < OLD_NAME.length) {
            return data;
        }
        String text = new String(data, StandardCharsets.ISO_8859_1);
        if (!text.contains(new String(OLD_NAME, StandardCharsets.ISO_8859_1))) {
            return data;
        }
        return text.replace(new String(OLD_NAME, StandardCharsets.ISO_8859_1),
                new String(NEW_NAME, StandardCharsets.ISO_8859_1)).getBytes(StandardCharsets.ISO_8859_1);
    }

    public static Object readObject(byte[] data) throws IOException, ClassNotFoundException {
        return BytesUtil.toObject(migrate(data));
    }
}
