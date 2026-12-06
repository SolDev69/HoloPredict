package dev.solcraft.mirainikkicraft.diary;

public class CombatDiary extends DiaryArchetype {

    public CombatDiary() {
        this.archetype =
                DiaryHandling.DiaryArchetypes.COMBAT_ARCHETYPE;
    }

    @Override
    public String getInstruction() {
        return """
                Your diary archetype is the Combat Diary.

                Your purpose is to predict encounters,
                combat, threats, and opportunities for evasion.

                PREDICTION RULES FOR COMBAT ARCHETYPE:
                - Prioritize nearby players and hostile mobs.
                - If another player is nearby, include at least
                  one prediction involving that player.
                - Refer to nearby players by their names.
                - Consider weapons, armor, health, distance,
                  and recent attacks.
                - Predict potential attacks and evasive actions.
                - Do not assume every nearby player is hostile.
                - Prioritize credible DEAD END warnings.
                - DO NOT INCLUDE REFERENCES TO NEARBY STRUCTURES, only predict outcomes related to potential combat encounters.
                """;
    }

    @Override
    public int getDiaryEntryCount() {
        return 3;
    }
}