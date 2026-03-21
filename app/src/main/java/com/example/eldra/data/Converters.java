package com.example.eldra.data;

import androidx.room.TypeConverter;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * Converters Room - Permet de convertir des types complexes
 *
 * Room ne sait pas nativement stocker List<String> ou Date.
 * Ce fichier lui apprend à les convertir en types simples (String, Long).
 */
public class Converters {

    // ═══════════════════════════════════════════════════════════════
    // CONVERSION DATE <-> LONG
    // ═══════════════════════════════════════════════════════════════

    /**
     * Convertit un timestamp (Long) en Date
     * Utilisé lors de la LECTURE depuis Room
     */
    @TypeConverter
    public static Date fromTimestamp(Long value) {
        return value == null ? null : new Date(value);
    }

    /**
     * Convertit une Date en timestamp (Long)
     * Utilisé lors de l'ÉCRITURE dans Room
     */
    @TypeConverter
    public static Long dateToTimestamp(Date date) {
        return date == null ? null : date.getTime();
    }

    // ═══════════════════════════════════════════════════════════════
    // CONVERSION LIST<STRING> <-> STRING
    // ═══════════════════════════════════════════════════════════════

    /**
     * Convertit une List<String> en String (CSV)
     * Exemple : ["08:00", "12:00", "20:00"] → "08:00,12:00,20:00"
     * Utilisé lors de l'ÉCRITURE dans Room
     */
    @TypeConverter
    public static String fromList(List<String> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        return String.join(",", list);
    }

    /**
     * Convertit une String (CSV) en List<String>
     * Exemple : "08:00,12:00,20:00" → ["08:00", "12:00", "20:00"]
     * Utilisé lors de la LECTURE depuis Room
     */
    @TypeConverter
    public static List<String> toList(String data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        return Arrays.asList(data.split(","));
    }
}