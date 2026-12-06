package dev.solcraft.mirainikkicraft.telemetry;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.diary.AdventureDiary;
import dev.solcraft.mirainikkicraft.diary.DiaryArchetype;
import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;

import java.util.*;

public class PlayerTelemetry {
    private static final double MIN_STRUCTURE_DETECTION_RADIUS = 512.0;
    private static final double MAX_STRUCTURE_DETECTION_RADIUS = 4096.0;
    private static final double MOB_DETECTION_RADIUS = 128.0;
    private static final double PLAYER_DETECTION_RADIUS = 128.0;

    private final Player player;
    private Inventory inventory;
    private final ServerLevel level;
    private final Map<String, Integer> structuresVisited = new HashMap<>();



    public final Map<String, Integer> getStructuresVisited() {
        return structuresVisited;
    }

    private String currentStructure = null;

    private Vec3 previousPosition;
    private Vec3 movement = Vec3.ZERO;
    private long time_passed = 0;

    public void passTime() {
        time_passed += 1;
    }

    private final Set<UUID> previousNearbyPlayers = new HashSet<>();

    public void invalidateDiaries() {
        for (ItemStack stack : player.getInventory()) {
            if (stack.getItem() instanceof FutureDiaryItem) {
                stack.set(ModComponents.DIARY_REFRESH_STATE, true);
            }
        }

        player.getInventory().setChanged();
    }

    public boolean hasNearbyPlayers() {
        return !previousNearbyPlayers.isEmpty();
    }

    private void updateNearbyPlayers() {
        if (!(player.level() instanceof ServerLevel currentLevel))
            return;

        Set<UUID> currentlyNearby = new HashSet<>();

        for (Player other : currentLevel.players()) {
            if (other == player || other.isSpectator() || !other.isAlive())
                continue;

            if (player.distanceTo(other) > PLAYER_DETECTION_RADIUS)
                continue;

            currentlyNearby.add(other.getUUID());
        }

        boolean nearbyPlayersChanged =
                !currentlyNearby.equals(previousNearbyPlayers);

        previousNearbyPlayers.clear();
        previousNearbyPlayers.addAll(currentlyNearby);

        if (nearbyPlayersChanged) {
            invalidateDiaries();
        }
    }


    private record StructureEncounter(
            String dimension,
            String type,
            long chunkPos
    ) {}


    private final Set<StructureEncounter> discoveredStructures =
            new HashSet<>();

    private void updateStructureEncounters() {
        if (!(player.level() instanceof ServerLevel currentLevel))
            return;

        Registry<Structure> registry = currentLevel.registryAccess()
                .lookupOrThrow(Registries.STRUCTURE);

        HolderSet<Structure> targets = HolderSet.direct(
                new ArrayList<>(registry.listElements().toList())
        );

        var current = currentLevel.structureManager()
                .getStructureWithPieceAt(
                        player.blockPosition(),
                        targets
                );

        if (!current.isValid()) {
            currentStructure = null;
            return;
        }

        var structureId = registry.getKey(current.getStructure());

        String structureName = structureId == null
                ? "unknown"
                : structureId.toString();

        currentStructure = structureName;

        var encounter = new StructureEncounter(
                currentLevel.dimension().toString(),
                structureName,
                current.getChunkPos().pack()
        );

        if (discoveredStructures.add(encounter)) {
            structuresVisited.merge(
                    structureName,
                    1,
                    Integer::sum
            );

            invalidateDiaries();
        }
    }

    public static class PlayerBehaviorProfile {
        private ServerStatsCounter stats;
        private Player player;
        private int jumps;
        public int getJumps() {
            return this.jumps;
        }

        public ServerStatsCounter getStats() {
            return this.stats;
        }

        public List<String> compileStats() {
            List<String> list = new ArrayList<>();
            for (var stat : BuiltInRegistries.CUSTOM_STAT) {
                int value = stats.getValue(Stats.CUSTOM, stat);

                if (value == 0)
                    continue;

                list.add(stat + ": " + value);
            }
            return list;
        }

        protected PlayerBehaviorProfile(Player player) {
            this.player = player;
            var level = player.level();
            var serverLevel = (ServerLevel)level;
            this.stats = serverLevel.getServer().getPlayerList().getPlayerStats(player);

            this.jumps = stats.getValue(Stats.CUSTOM, Stats.JUMP);

            int deaths = stats.getValue(Stats.CUSTOM, Stats.DEATHS);

            int distanceWalked = stats.getValue(
                    Stats.CUSTOM,
                    Stats.WALK_ONE_CM
            );
        }
    }

    private final PlayerBehaviorProfile profile;

    public PlayerTelemetry(Player player) {
        this.player = player;
        this.inventory = player.getInventory();
        this.level = (ServerLevel) player.level();
        this.profile = new PlayerBehaviorProfile(player);
    }

    private final Map<String, Integer> mobEncounters = new HashMap<>();
    private final Set<UUID> previousNearbyMobs = new HashSet<>();

    private record MobObservation(
            String type,
            double distance,
            boolean monster,
            boolean targetingPlayer,
            boolean hasLineOfSightOfPlayer
    ) {}

    private List<MobObservation> nearbyMobs = List.of();

    private void updateMobEncounters() {
        if (!(player.level() instanceof ServerLevel currentLevel)) {
            return;
        }

        var mobs = currentLevel.getEntitiesOfClass(
                Mob.class,
                player.getBoundingBox().inflate(MOB_DETECTION_RADIUS),
                mob -> mob.isAlive()
                        && player.distanceTo(mob) <= MOB_DETECTION_RADIUS
        );

        Set<UUID> currentlyNearby = new HashSet<>();
        List<MobObservation> observations = new ArrayList<>();

        for (Mob mob : mobs) {
            String type = BuiltInRegistries.ENTITY_TYPE
                    .getKey(mob.getType())
                    .toString();

            currentlyNearby.add(mob.getUUID());

            if (!previousNearbyMobs.contains(mob.getUUID())) {
                mobEncounters.merge(type, 1, Integer::sum);
            }

            observations.add(new MobObservation(
                    type,
                    player.distanceTo(mob),
                    mob.getType().getCategory() == MobCategory.MONSTER,
                    mob.getTarget() == player,
                    mob.getSensing().hasLineOfSight(player)
            ));
        }

        previousNearbyMobs.clear();
        previousNearbyMobs.addAll(currentlyNearby);

        nearbyMobs = List.copyOf(observations);
    }


    public static Inventory getInventory(Player player) {
        return player.getInventory();
    }

    public void syncInventory() {
        this.inventory = getInventory(this.player);
    }


    private static String getPlayerString(Player player) {
        return "Player (" + player.getName().getString() + ") ";
    }

    public final Player getPlayer() {
        return this.player;
    }

    @Override
    public String toString() {
        return collectTelemetry();
    }


    private StringBuilder buildChain1(StringJoiner joiner) {
        StringBuilder chain1 = new StringBuilder();
        // Handle Inventory
        if (!player.getInventory().isEmpty()) {
            for (ItemStack stack : inventory) {
                if (!stack.isEmpty()) {
                    joiner.add(stack.getCount() + "x " + stack.getHoverName().getString());
                }
            }
            if (!joiner.toString().isEmpty()) {
                chain1.append(getPlayerString(player)).append("has the following items in his inventory: ");
                chain1.append(joiner);
            }
        }

        if (chain1.isEmpty()) {
            chain1.append(getPlayerString(player)).append("has an empty inventory");
        }
        return chain1;
    }

    private StringBuilder buildChain2() {
        // Handle position
        StringBuilder chain2 = new StringBuilder();
        chain2.append(getPlayerString(player)).append("at position: ").append(player.position());
        return chain2;
    }

    private StringBuilder buildChain3() {
        // Handle biome
        StringBuilder chain3 = new StringBuilder();
        chain3.append(getPlayerString(player)).append("is in a ").append(level.getBiome(player.getOnPos()).getRegisteredName()).append(" biome.");
        return chain3;
    }


    private StringBuilder buildChain4And6() {
        StringBuilder result = new StringBuilder();

        Registry<Structure> registry = level.registryAccess()
                .lookupOrThrow(Registries.STRUCTURE);

        List<Holder<Structure>> holders =
                new ArrayList<>(registry.listElements().toList());

        HolderSet<Structure> targets = HolderSet.direct(holders);

        // 1. Update exploration history first
        var current = level.structureManager()
                .getStructureWithPieceAt(player.blockPosition(), targets);

        if (current.isValid()) {
            Structure structureType = current.getStructure();

            var structureId = registry.getKey(structureType);
            String structureName = structureId == null
                    ? "unknown"
                    : structureId.toString();

            if (!structureName.equals(currentStructure)) {
                currentStructure = structureName;

                structuresVisited.merge(
                        structureName,
                        1,
                        Integer::sum
                );
            }

            result.append("Player is inside: ")
                    .append(structureName)
                    .append(". ");
        } else {
            currentStructure = null;
        }

        // 2. Calculate exploration experience
        int totalVisited = structuresVisited.values()
                .stream()
                .mapToInt(Integer::intValue)
                .sum();

        double detectionRadius = Math.min(
                MIN_STRUCTURE_DETECTION_RADIUS + totalVisited * 16.0,
                MAX_STRUCTURE_DETECTION_RADIUS
        );

        // 3. Search for nearby structures
        var nearest = level.getChunkSource()
                .getGenerator()
                .findNearestMapStructure(
                        level,
                        targets,
                        player.blockPosition(),
                        (int)(detectionRadius/16.0),
                        false
                );

        if (nearest != null) {
            BlockPos structurePos = nearest.getFirst();
            BlockPos playerPos = player.blockPosition();

            double dx = structurePos.getX() - playerPos.getX();
            double dz = structurePos.getZ() - playerPos.getZ();

            double distance = Math.hypot(dx, dz);

            if (distance <= detectionRadius) {
                result.append("Nearby structure: ")
                        .append(nearest.getSecond().getRegisteredName())
                        .append(" (")
                        .append(Math.round(distance))
                        .append(" blocks away horizontally)")
                        .append(" at coordinates (X: ")
                        .append(structurePos.getX())
                        .append(", Y: ")
                        .append(structurePos.getY())
                        .append(", Z: ")
                        .append(structurePos.getZ())
                        .append("). ");
            } else {
                result.append("No structures detected within ")
                        .append((int) detectionRadius)
                        .append(" blocks. ");
            }
        } else {
            result.append("No nearby structures found. ");
        }

        // 4. Exploration statistics
        result.append("Player has visited ")
                .append(totalVisited)
                .append(" structures. ");

        result.append("Structure types visited: ")
                .append(structuresVisited);

        return result;
    }

    private static final int ATTACK_TIMEOUT = 200;

    private String lastAttacker = null;
    private String lastAttackerType = null;
    private int lastAttackTick;
    private float lastDamageTaken;

    private final Map<String, Integer> attacksReceived =
            new HashMap<>();

    public void recordHit(LivingEntity attacker, float damage) {
        lastAttacker = attacker.getName().getString();

        lastAttackerType = BuiltInRegistries.ENTITY_TYPE
                .getKey(attacker.getType())
                .toString();

        lastAttackTick = player.tickCount;
        lastDamageTaken = damage;

        String key = attacker instanceof Player
                ? lastAttacker
                : lastAttackerType;

        attacksReceived.merge(key, 1, Integer::sum);

        invalidateDiaries();
    }

    public boolean isUnderAttack() {
        return lastAttacker != null
                && player.tickCount - lastAttackTick < ATTACK_TIMEOUT;
    }

    private StringBuilder buildAttackChain() {
        return new StringBuilder()
                .append("Recently attacked: ")
                .append(isUnderAttack())
                .append("; Last attacker: ")
                .append(lastAttacker == null ? "None" : lastAttacker)
                .append("; Attacker type: ")
                .append(lastAttackerType == null ? "None" : lastAttackerType)
                .append("; Last reported damage: ")
                .append(lastDamageTaken)
                .append("; Seconds since last attack: ")
                .append(lastAttacker == null
                        ? "N/A"
                        : (player.tickCount - lastAttackTick) / 20)
                .append("; Historical attacks received: ")
                .append(attacksReceived);
    }

    public String collectTelemetry() {
        StringJoiner builderJoiner = new StringJoiner("; ");
        StringJoiner joiner = new StringJoiner(", ");
        StringBuilder chain1 = buildChain1(joiner);
        StringBuilder chain2 = buildChain2();
        StringBuilder chain3 = buildChain3();
        StringBuilder chain4 = buildChain4And6();

        // Handle player movement
        StringBuilder chain5 = new StringBuilder();
        chain5.append("Player displacement over last second (X/Y/Z blocks): ");
        chain5.append(this.movement);


        StringBuilder chain7 = getTimeData();

        StringBuilder chain8 = new StringBuilder();
        chain8.append("This player has the following statistics according to Minecraft: ")
                .append(profile.compileStats());


        StringBuilder chain9 = buildChain9();
        StringBuilder survival = buildSurvivalChain();
        StringBuilder mobEncounters = buildMobChain();
        return builderJoiner.
                add(chain1).
                add(chain2).
                add(chain3).
                add(chain4).
                add(chain5).
                add(chain7).
                add(chain8).
                add(chain9).
//                    add(", because we are the DISCOVERY archetype, do not include warnings about nearby players unless the result is a DEAD_END, ").
                add(buildAttackChain()).
                add(survival).
                add(mobEncounters).
                toString();
    }

    private String getDayPhase(long time) {
        long ticks = Math.floorMod(time, 24000L);

        if (ticks < 6000) return "MORNING";
        if (ticks < 12000) return "AFTERNOON";
        if (ticks < 13000) return "SUNSET";
        if (ticks < 23000) return "NIGHT";

        return "SUNRISE";
    }

    public String buildPlayerInventory(Player p) {
        StringJoiner joiner = new StringJoiner(", ");
        StringBuilder chain1 = new StringBuilder();
        if (!p.getInventory().isEmpty()) {
            for (ItemStack stack : inventory) {
                if (!stack.isEmpty()) {
                    joiner.add(stack.getCount() + "x " + stack.getHoverName().getString());
                }
            }
            if (!joiner.toString().isEmpty()) {
                chain1.append(getPlayerString(p)).append("has the following items in his inventory: ");
                chain1.append(joiner);
            }
        }

        if (chain1.isEmpty()) {
            chain1.append(getPlayerString(p)).append("has an empty inventory");
        }

        return chain1.toString();
    }

    public void updatePlayerDataInfo() {
        var currentPosition = player.position();

        if (previousPosition != null) {
            movement = currentPosition.subtract(previousPosition);
        }

        previousPosition = currentPosition;

        updateMobEncounters();
        updateNearbyPlayers();
        updateStructureEncounters();
    }

    private final Random localRandom = new Random();

    private int getOffset() {

        int visited = structuresVisited.size();

        // Maximum offset decreases as the player explores more.
        int maxOffset = Math.max(100, 1200 / (1 + visited / 3));

        // Minimum 100 ticks, maximum determined by experience.
        return 100 + localRandom.nextInt(maxOffset - 100 + 1);
    }

    private @NonNull StringBuilder getTimeData() {
        long time = level.getDefaultClockTime();

        return new StringBuilder()
                .append("Current Minecraft clock: ")
                .append(formatTime(time))
                .append("; Current daylight phase: ")
                .append(getDayPhase(time))
                .append("; Sun above horizon: ")
                .append(Math.floorMod(time, 24000L) < 12000);
    }

    private StringBuilder buildMobChain() {
        StringBuilder chain = new StringBuilder();

        chain.append("Historical mob encounters: ")
                .append(mobEncounters)
                .append("; ");

        chain.append("Nearby mobs: ");

        if (nearbyMobs.isEmpty()) {
            return chain.append("None detected.");
        }

        nearbyMobs.stream()
                .sorted(Comparator
                        .comparing(MobObservation::targetingPlayer)
                        .reversed()
                        .thenComparingDouble(MobObservation::distance))
                .limit(20)
                .forEach(mob -> {
                    chain.append("\n")
                            .append(mob.type())
                            .append(", Distance: ")
                            .append(Math.round(mob.distance()))
                            .append(" blocks")
                            .append(", Monster category: ")
                            .append(mob.monster())
                            .append(", Targeting player: ")
                            .append(mob.targetingPlayer())
                            .append(", Has line of sight of player: ")
                            .append(mob.hasLineOfSightOfPlayer());
                });

        return chain;
    }

    private StringBuilder buildChain9() {
        StringBuilder chain = new StringBuilder(
                "Nearby players: "
        );

        int detected = 0;

        if (!(player.level() instanceof ServerLevel currentLevel)) {
            return chain.append("Unavailable.");
        }

        for (Player other : currentLevel.players()) {
            if (other == player || other.isSpectator()) {
                continue;
            }

            if (!other.isAlive()) {
                continue;
            }

            if (!level.getServer().getPlayerList().getPlayers().contains(other)) {
                continue;
            }

            double distance = player.distanceTo(other);

            if (distance > PLAYER_DETECTION_RADIUS) {
                continue;
            }

            detected++;

            chain.append("\nPlayer: ")
                    .append(other.getName().getString())
                    .append(", Distance: ")
                    .append(Math.round(distance))
                    .append(" blocks")
                    .append(", Health: ")
                    .append(other.getHealth())
                    .append("/")
                    .append(other.getMaxHealth())
                    .append(", Armor: ")
                    .append(other.getArmorValue())
                    .append(", Main hand: ")
                    .append(other.getMainHandItem()
                            .getHoverName().getString())
                    .append(", Offhand: ")
                    .append(other.getOffhandItem()
                            .getHoverName().getString())
                    .append(" , Inventory: ")
                    .append(buildPlayerInventory(other))
                    .append(", Sprinting: ")
                    .append(other.isSprinting())
                    .append(", Crouching: ")
                    .append(other.isCrouching());
        }

        if (detected == 0) {
            chain.append("None detected.");
        }

        return chain;
    }

    private StringBuilder buildSurvivalChain() {
        return new StringBuilder()
                .append("Health: ").append(player.getHealth())
                .append("/").append(player.getMaxHealth())
                .append(", Armor: ").append(player.getArmorValue())
                .append(", Hunger: ")
                .append(player.getFoodData().getFoodLevel())
                .append(", On fire: ").append(player.isOnFire())
                .append(", Air supply: ").append(player.getAirSupply())
                .append(", Fall distance: ").append(player.fallDistance)
                .append(", Active effects: ").append(player.getActiveEffects());
    }

    public @NonNull String formatTime(long timeOfDay) {
        long hour = ((timeOfDay / 1000 + 6) % 24);
        long minute = ((timeOfDay % 1000) * 60 / 1000);

        return String.format("%02d:%02d", hour, minute);
    }
}
