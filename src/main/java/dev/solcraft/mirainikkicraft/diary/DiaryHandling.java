package dev.solcraft.mirainikkicraft.diary;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public class DiaryHandling {
    public enum DiaryArchetypes {
        ADVENTURE_ARCHETYPE,
        COMBAT_ARCHETYPE
    }

    public static Map<Player, DiaryArchetypes> map = new HashMap<>();
}