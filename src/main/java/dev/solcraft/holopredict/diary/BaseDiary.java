package dev.solcraft.holopredict.diary;

public abstract class BaseDiary {
    public BaseDiary(DiaryArchetypes archetype) {
        this.archetype = archetype;
    }
    public DiaryArchetypes archetype;
    public abstract String getInstruction();
    public abstract int getDiaryEntryCount();
    public DiaryArchetypes getArchetype() {
        return archetype;
    }
}
