package dev.solcraft.mirainikkicraft.diary;

public abstract class DiaryArchetype {
    public DiaryHandling.DiaryArchetypes archetype;
    public abstract String getInstruction();

    public DiaryHandling.DiaryArchetypes getArchetype() {
        return archetype;
    }
}
