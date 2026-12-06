package dev.solcraft.mirainikkicraft.diary;

public class DiaryHandling {
    public enum DiaryArchetypes {
        ADVENTURE_ARCHETYPE,
        COMBAT_ARCHETYPE;
    }

    public static String getDiaryArchetypeString(DiaryArchetypes archetype) {
        return switch (archetype) {
            case ADVENTURE_ARCHETYPE -> "adventure_diary";
            case COMBAT_ARCHETYPE -> "combat_diary";
        };
    }
}