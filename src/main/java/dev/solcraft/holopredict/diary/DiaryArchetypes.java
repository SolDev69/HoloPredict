package dev.solcraft.holopredict.diary;

public enum DiaryArchetypes {
    ADMIN_ARCHETYPE,
    ADVENTURE_ARCHETYPE,
    COMBAT_ARCHETYPE;

    public static String getDiaryArchetypeString(DiaryArchetypes archetype) {
        return switch (archetype) {
            case ADMIN_ARCHETYPE -> "admin_diary";
            case ADVENTURE_ARCHETYPE -> "adventure_diary";
            case COMBAT_ARCHETYPE -> "combat_diary";
        };
    }
}