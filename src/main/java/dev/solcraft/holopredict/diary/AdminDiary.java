package dev.solcraft.holopredict.diary;

import dev.solcraft.holopredict.HoloPredictEntrypoint;
import dev.solcraft.holopredict.items.FutureDiaryItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class AdminDiary extends BaseDiary {
    private int count = 0;
    private final List<String> instructions =  new ArrayList<>();

    public AdminDiary() {
        super(DiaryArchetypes.ADMIN_ARCHETYPE);
    }

    @Override
    public String getInstruction() {
        StringBuilder initInstruction = new StringBuilder("""
               You are an admin diary. Predict based off the following information:
               """);
        var values = HoloPredictEntrypoint.archetypeRegistry.values();
        var keys = HoloPredictEntrypoint.archetypeRegistry.keySet();
        for (int i = 0 ; i < values.size(); i++ ) {
            this.count += values.stream().toList().get(i).getDiaryEntryCount();
        }
        if (instructions.isEmpty()) {
            var list = values.stream().toList();
            for (int i = 0 ; i < keys.size(); i++ ) {
                if (this != list.get(i)) {
                    instructions.add(list.get(i).getInstruction());
                }
            }
        }
        HoloPredictEntrypoint.telemetryManager.getTelemetryMap().keySet().forEach(key -> {
            initInstruction.append("Player ").append(key.getName().getString()).append(" telemetry: ").append(HoloPredictEntrypoint.telemetryManager.getTelemetryMap().get(key).collectTelemetry());
        });
        initInstruction.append("You are all of the following diaries: ")
                .append(String.join(", ", instructions));
        return initInstruction.toString();
    }

    @Override
    public int getDiaryEntryCount() {
        return count;
    }
}
