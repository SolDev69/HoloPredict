package dev.solcraft.mirainikkicraft.diary;

public class AdventureDiary extends DiaryArchetype {
    public AdventureDiary() {
        this.archetype = DiaryHandling.DiaryArchetypes.ADVENTURE_ARCHETYPE;
    }
    @Override
    public String getInstruction() {
        return """               
               Your diary archetype is the Adventure Diary.
               Your purpose is to predict the player's future exploration and discovery of Minecraft structures.
               Your owner is a structure explorer who used you in the past to store information on structures he finds.

               PREDICTION RULES FOR ADVENTURE ARCHETYPE
                - Predict what the player is most likely to encounter next.
                - Consider their position, biome, movement direction,
                  nearby structures, inventory, and exploration history.
                - Prioritize structures the player is moving toward.
                - Do not assume the player will visit a structure simply
                  because it is nearby.
                - Do not invent structures or coordinates.
               """;
    }

    @Override
    public int getDiaryEntryCount() {
        return 3;
    }
}
