package dev.solcraft.mirainikkicraft.diary;

public record DiaryNode(
        int day,
        String timestamp,
        String text,
        int distanceFromDeadEnd,
        DiaryHandling.DiaryArchetypes archetype,
        int nodeIndex
) {
    public boolean isDeadEnd() {
        return distanceFromDeadEnd == 0;
    }

    public boolean isSafe() {
        return distanceFromDeadEnd == -1;
    }

    public int parentIndex() {
        return nodeIndex / 2;
    }

    public int leftChildIndex() {
        return nodeIndex * 2;
    }

    public int rightChildIndex() {
        return nodeIndex * 2 + 1;
    }
}