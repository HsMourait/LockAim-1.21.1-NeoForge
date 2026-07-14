package com.hsmourait.lockaim;

import java.util.Arrays;
import java.util.List;

import org.apache.commons.lang3.tuple.Pair;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {

    public enum Mode {
        GRAB,
        ASSIST
    }

    public enum SearchMode {
        NEAREST,
        CROSSHAIR
    }

    public enum ListMode {
        BLACKLIST,
        WHITELIST
    }

    public static final Config CONFIG;
    public static final ModConfigSpec SPEC;

    static {
        Pair<Config, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(Config::new);
        CONFIG = pair.getLeft();
        SPEC = pair.getRight();
    }

    // Mode selection
    public final ModConfigSpec.EnumValue<Mode> mode;

    // ---- Grab Mode ----
    public final ModConfigSpec.EnumValue<SearchMode> grabSearchMode;
    public final ModConfigSpec.DoubleValue grabSearchRadius;
    public final ModConfigSpec.BooleanValue grabObstacleCheck;

    // ---- Assist Mode ----
    public final ModConfigSpec.DoubleValue assistSearchAngle;
    public final ModConfigSpec.DoubleValue assistSearchRadius;
    public final ModConfigSpec.BooleanValue assistObstacleCheck;

    // ---- Shared Entity Filter (used by both modes) ----
    public final ModConfigSpec.EnumValue<ListMode> listMode;
    public final ModConfigSpec.ConfigValue<List<? extends String>> entityList;

    private Config(ModConfigSpec.Builder builder) {
        mode = builder
                .comment("Mode selection")
                .translation("lock_aim.configuration.mode")
                .defineEnum("mode", Mode.GRAB);

        // Grab settings
        grabSearchMode = builder
                .comment("Grab search mode: NEAREST = nearest entity, CROSSHAIR = entity closest to crosshair")
                .translation("lock_aim.configuration.grabSearchMode")
                .defineEnum("grabSearchMode", SearchMode.NEAREST);
        grabSearchRadius = builder
                .comment("Grab search distance in blocks (1.0 ~ 64.0)")
                .translation("lock_aim.configuration.grabSearchRadius")
                .defineInRange("grabSearchRadius", 32.0, 1.0, 64.0);
        grabObstacleCheck = builder
                .comment("Grab obstacle check: when enabled, will not target entities behind walls")
                .translation("lock_aim.configuration.grabObstacleCheck")
                .define("grabObstacleCheck", true);

        // Assist settings
        assistSearchAngle = builder
                .comment("Assist lock angle: target must be within this angle from crosshair (1.0 ~ 90.0 degrees)")
                .translation("lock_aim.configuration.assistSearchAngle")
                .defineInRange("assistSearchAngle", 30.0, 1.0, 90.0);
        assistSearchRadius = builder
                .comment("Assist search distance in blocks (1.0 ~ 64.0)")
                .translation("lock_aim.configuration.assistSearchRadius")
                .defineInRange("assistSearchRadius", 32.0, 1.0, 64.0);
        assistObstacleCheck = builder
                .comment("Assist obstacle check: when enabled, will not target entities behind walls")
                .translation("lock_aim.configuration.assistObstacleCheck")
                .define("assistObstacleCheck", true);

        // Shared entity filter
        listMode = builder
                .comment("Entity list filter mode: BLACKLIST = exclude listed entities, WHITELIST = only target listed entities")
                .translation("lock_aim.configuration.listMode")
                .defineEnum("listMode", ListMode.BLACKLIST);
        entityList = builder
                .comment("Entity registry names to filter (e.g. minecraft:armor_stand)")
                .translation("lock_aim.configuration.entityList")
                .defineListAllowEmpty("entityList",
                        Arrays.asList("minecraft:armor_stand", "minecraft:bat"),
                        () -> "",
                        obj -> obj instanceof String);
    }
}