package dev.sculkpact;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 幽匿契约 JSON 配置（config/sculkpact.json，游戏 config 目录，非工程目录）。
 *
 * <p>首版零硬依赖（不使用 Cloth Config）：首次运行生成默认文件；字段缺失一律回退默认值；
 * 解析失败时整份回退默认值并保留日志，不影响启动。多余字段静默忽略。</p>
 *
 * <p>字段：振动折算（radius / maxGainPerTick / sameTypeStacking / alertDecayPerTick /
 * logUnknownEvents）+ 警觉分档惩罚（punish.*：阈值、各档开关/强度、监守者联动、
 * 音爆伤害、效果时长等）。</p>
 */
public final class SculkPactConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "sculkpact.json";

    // ---- 振动折算默认值 ----
    public static final int DEFAULT_RADIUS = 8;
    public static final int DEFAULT_MAX_GAIN_PER_TICK = 20;
    public static final int DEFAULT_SAME_TYPE_STACKING = 4;
    public static final float DEFAULT_ALERT_DECAY_PER_TICK = 0.02F;
    public static final boolean DEFAULT_LOG_UNKNOWN_EVENTS = false;
    public static final boolean DEFAULT_DEBUG = false;
    public static final boolean DEFAULT_DEBUG_LOG_VIBRATION = true;

    // ---- 惩罚默认值 ----
    public static final int DEFAULT_THRESHOLD_LOW = 30;
    public static final int DEFAULT_THRESHOLD_MID = 60;
    public static final int DEFAULT_THRESHOLD_HIGH = 100;
    public static final boolean DEFAULT_TIER_ENABLED = true;
    public static final float DEFAULT_TIER_INTENSITY = 1.0F;
    public static final boolean DEFAULT_PUNISH_ENABLED = true;
    public static final boolean DEFAULT_WARDEN_ENABLED = true;
    public static final boolean DEFAULT_RESET_ON_PUNISH = false;
    public static final float DEFAULT_SONIC_BOOM_DAMAGE = 6.0F;
    public static final int DEFAULT_SHRIEK_RADIUS = 8;
    public static final int DEFAULT_WARDEN_DISTANCE = 4;
    public static final int DEFAULT_DARKNESS_DURATION = 100;
    public static final int DEFAULT_SLOWNESS_DURATION = 100;
    public static final int DEFAULT_SLOWNESS_AMPLIFIER = 1;

    private static volatile SculkPactConfig instance = defaults();

    private final int radius;
    private final int maxGainPerTick;
    private final int sameTypeStacking;
    private final float alertDecayPerTick;
    private final boolean logUnknownEvents;
    private final boolean debug;
    private final boolean debugLogVibration;

    private final int thresholdLow;
    private final int thresholdMid;
    private final int thresholdHigh;
    private final boolean tierLowEnabled;
    private final float tierLowIntensity;
    private final boolean tierMidEnabled;
    private final float tierMidIntensity;
    private final boolean tierHighEnabled;
    private final float tierHighIntensity;
    private final boolean punishEnabled;
    private final boolean wardenEnabled;
    private final boolean resetOnPunish;
    private final float sonicBoomDamage;
    private final int shriekRadius;
    private final int wardenDistance;
    private final int darknessDuration;
    private final int slownessDuration;
    private final int slownessAmplifier;

    public SculkPactConfig(int radius, int maxGainPerTick, int sameTypeStacking,
                            float alertDecayPerTick, boolean logUnknownEvents,
                            boolean debug, boolean debugLogVibration,
                            int thresholdLow, int thresholdMid, int thresholdHigh,
                            boolean tierLowEnabled, float tierLowIntensity,
                            boolean tierMidEnabled, float tierMidIntensity,
                            boolean tierHighEnabled, float tierHighIntensity,
                            boolean punishEnabled, boolean wardenEnabled, boolean resetOnPunish,
                            float sonicBoomDamage, int shriekRadius, int wardenDistance,
                            int darknessDuration, int slownessDuration, int slownessAmplifier) {
        this.radius = radius;
        this.maxGainPerTick = maxGainPerTick;
        this.sameTypeStacking = sameTypeStacking;
        this.alertDecayPerTick = alertDecayPerTick;
        this.logUnknownEvents = logUnknownEvents;
        this.debug = debug;
        this.debugLogVibration = debugLogVibration;
        this.thresholdLow = thresholdLow;
        this.thresholdMid = thresholdMid;
        this.thresholdHigh = thresholdHigh;
        this.tierLowEnabled = tierLowEnabled;
        this.tierLowIntensity = tierLowIntensity;
        this.tierMidEnabled = tierMidEnabled;
        this.tierMidIntensity = tierMidIntensity;
        this.tierHighEnabled = tierHighEnabled;
        this.tierHighIntensity = tierHighIntensity;
        this.punishEnabled = punishEnabled;
        this.wardenEnabled = wardenEnabled;
        this.resetOnPunish = resetOnPunish;
        this.sonicBoomDamage = sonicBoomDamage;
        this.shriekRadius = shriekRadius;
        this.wardenDistance = wardenDistance;
        this.darknessDuration = darknessDuration;
        this.slownessDuration = slownessDuration;
        this.slownessAmplifier = slownessAmplifier;
    }

    private static SculkPactConfig defaults() {
        return new SculkPactConfig(DEFAULT_RADIUS, DEFAULT_MAX_GAIN_PER_TICK,
                DEFAULT_SAME_TYPE_STACKING, DEFAULT_ALERT_DECAY_PER_TICK,
                DEFAULT_LOG_UNKNOWN_EVENTS, DEFAULT_DEBUG, DEFAULT_DEBUG_LOG_VIBRATION,
                DEFAULT_THRESHOLD_LOW, DEFAULT_THRESHOLD_MID, DEFAULT_THRESHOLD_HIGH,
                DEFAULT_TIER_ENABLED, DEFAULT_TIER_INTENSITY,
                DEFAULT_TIER_ENABLED, DEFAULT_TIER_INTENSITY,
                DEFAULT_TIER_ENABLED, DEFAULT_TIER_INTENSITY,
                DEFAULT_PUNISH_ENABLED, DEFAULT_WARDEN_ENABLED, DEFAULT_RESET_ON_PUNISH,
                DEFAULT_SONIC_BOOM_DAMAGE, DEFAULT_SHRIEK_RADIUS, DEFAULT_WARDEN_DISTANCE,
                DEFAULT_DARKNESS_DURATION, DEFAULT_SLOWNESS_DURATION, DEFAULT_SLOWNESS_AMPLIFIER);
    }

    /** 当前生效配置（永不为 null）。 */
    public static SculkPactConfig get() {
        return instance;
    }

    /** 供 /sculkpact debug 命令临时切换 debug 开关 — 不写回文件，reload 后还原。 */
    public static void setForDebug(SculkPactConfig cfg) {
        instance = cfg;
    }

    /** 配置文件绝对路径（FabricLoader#getConfigDir 已核实存在）。 */
    public static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    /** 首次加载：文件不存在则写默认文件，然后读取。 */
    public static void load() {
        Path path = configPath();
        try {
            if (!Files.exists(path)) {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(toJson(defaults())), StandardCharsets.UTF_8);
                SculkPact.LOGGER.info("Created default config at {}", path);
                instance = defaults();
                return;
            }
            String text = Files.readString(path, StandardCharsets.UTF_8);
            instance = parse(JsonParser.parseString(text));
            SculkPact.LOGGER.info("Loaded config from {} (radius={}, maxGainPerTick={}, punish={}, tiers={}/{}/{})",
                    path, instance.radius, instance.maxGainPerTick, instance.punishEnabled,
                    instance.thresholdLow, instance.thresholdMid, instance.thresholdHigh);
        } catch (Exception e) {
            SculkPact.LOGGER.warn("Failed to load config {}, falling back to defaults", path, e);
            instance = defaults();
        }
    }

    /** 重新读取配置文件（/sculkpact reload 与调试用）。 */
    public static void reload() {
        load();
    }

    private static SculkPactConfig parse(JsonElement root) {
        if (root == null || !root.isJsonObject()) {
            return defaults();
        }
        JsonObject o = root.getAsJsonObject();
        int radius = intField(o, "radius", DEFAULT_RADIUS);
        int maxGain = intField(o, "maxGainPerTick", DEFAULT_MAX_GAIN_PER_TICK);
        int sameType = sameTypeStacking(o.get("sameTypeStacking"));
        float decay = floatField(o, "alertDecayPerTick", DEFAULT_ALERT_DECAY_PER_TICK);
        boolean logUnknown = boolField(o, "logUnknownEvents", DEFAULT_LOG_UNKNOWN_EVENTS);
        boolean debug = boolField(o, "debug", DEFAULT_DEBUG);
        boolean debugLogVibration = boolField(o, "debugLogVibration", DEFAULT_DEBUG_LOG_VIBRATION);

        if (radius <= 0) {
            radius = DEFAULT_RADIUS;
        }
        if (maxGain < 0) {
            maxGain = 0;
        }
        if (decay < 0.0F) {
            decay = 0.0F;
        }

        JsonObject punish = objectField(o, "punish");
        JsonObject thresholds = objectField(punish, "thresholds");
        int thresholdLow = intField(thresholds, "low", intField(punish, "low", DEFAULT_THRESHOLD_LOW));
        int thresholdMid = intField(thresholds, "mid", intField(punish, "mid", DEFAULT_THRESHOLD_MID));
        int thresholdHigh = intField(thresholds, "high", intField(punish, "high", DEFAULT_THRESHOLD_HIGH));

        JsonObject tiers = objectField(punish, "tiers");
        JsonObject tierLow = objectField(tiers, "low");
        JsonObject tierMid = objectField(tiers, "mid");
        JsonObject tierHigh = objectField(tiers, "high");
        boolean tierLowEnabled = boolField(tierLow, "enabled",
                boolField(punish, "lowEnabled", DEFAULT_TIER_ENABLED));
        float tierLowIntensity = floatField(tierLow, "intensity",
                floatField(punish, "lowIntensity", DEFAULT_TIER_INTENSITY));
        boolean tierMidEnabled = boolField(tierMid, "enabled",
                boolField(punish, "midEnabled", DEFAULT_TIER_ENABLED));
        float tierMidIntensity = floatField(tierMid, "intensity",
                floatField(punish, "midIntensity", DEFAULT_TIER_INTENSITY));
        boolean tierHighEnabled = boolField(tierHigh, "enabled",
                boolField(punish, "highEnabled", DEFAULT_TIER_ENABLED));
        float tierHighIntensity = floatField(tierHigh, "intensity",
                floatField(punish, "highIntensity", DEFAULT_TIER_INTENSITY));

        boolean punishEnabled = boolField(punish, "enabled", DEFAULT_PUNISH_ENABLED);
        JsonObject warden = objectField(punish, "warden");
        boolean wardenEnabled = boolField(warden, "enabled",
                boolField(punish, "wardenEnabled", DEFAULT_WARDEN_ENABLED));
        boolean resetOnPunish = boolField(punish, "resetOnPunish", DEFAULT_RESET_ON_PUNISH);
        float sonicBoomDamage = floatField(punish, "sonicBoomDamage", DEFAULT_SONIC_BOOM_DAMAGE);
        int shriekRadius = intField(punish, "shriekRadius", DEFAULT_SHRIEK_RADIUS);
        int wardenDistance = intField(punish, "wardenDistance", DEFAULT_WARDEN_DISTANCE);
        int darknessDuration = intField(punish, "darknessDuration", DEFAULT_DARKNESS_DURATION);
        int slownessDuration = intField(punish, "slownessDuration", DEFAULT_SLOWNESS_DURATION);
        int slownessAmplifier = intField(punish, "slownessAmplifier", DEFAULT_SLOWNESS_AMPLIFIER);

        if (thresholdLow <= 0) {
            thresholdLow = DEFAULT_THRESHOLD_LOW;
        }
        if (thresholdMid <= 0) {
            thresholdMid = DEFAULT_THRESHOLD_MID;
        }
        if (thresholdHigh <= 0) {
            thresholdHigh = DEFAULT_THRESHOLD_HIGH;
        }
        if (thresholdMid < thresholdLow) {
            thresholdMid = thresholdLow;
        }
        if (thresholdHigh < thresholdMid) {
            thresholdHigh = thresholdMid;
        }
        if (tierLowIntensity < 0.0F) {
            tierLowIntensity = 0.0F;
        }
        if (tierMidIntensity < 0.0F) {
            tierMidIntensity = 0.0F;
        }
        if (tierHighIntensity < 0.0F) {
            tierHighIntensity = 0.0F;
        }
        if (sonicBoomDamage < 0.0F) {
            sonicBoomDamage = 0.0F;
        }
        if (shriekRadius < 0) {
            shriekRadius = 0;
        }
        if (wardenDistance < 1) {
            wardenDistance = DEFAULT_WARDEN_DISTANCE;
        }
        if (darknessDuration < 0) {
            darknessDuration = 0;
        }
        if (slownessDuration < 0) {
            slownessDuration = 0;
        }
        if (slownessAmplifier < 0) {
            slownessAmplifier = 0;
        }

        return new SculkPactConfig(radius, maxGain, sameType, decay, logUnknown,
                debug, debugLogVibration,
                thresholdLow, thresholdMid, thresholdHigh,
                tierLowEnabled, tierLowIntensity,
                tierMidEnabled, tierMidIntensity,
                tierHighEnabled, tierHighIntensity,
                punishEnabled, wardenEnabled, resetOnPunish,
                sonicBoomDamage, shriekRadius, wardenDistance,
                darknessDuration, slownessDuration, slownessAmplifier);
    }

    /** sameTypeStacking 同时接受 bool（true=1, false=0=不限）与 int（每 tick 同一事件类型最大增益次数）。 */
    private static int sameTypeStacking(JsonElement el) {
        if (el == null || el.isJsonNull()) {
            return DEFAULT_SAME_TYPE_STACKING;
        }
        try {
            if (el.getAsJsonPrimitive().isBoolean()) {
                return el.getAsBoolean() ? 1 : 0;
            }
            return el.getAsInt();
        } catch (Exception e) {
            return DEFAULT_SAME_TYPE_STACKING;
        }
    }

    /** 取嵌套对象；缺失或类型不符时返回空对象（字段回退默认值）。 */
    private static JsonObject objectField(JsonObject o, String key) {
        JsonElement el = o.get(key);
        if (el != null && el.isJsonObject()) {
            return el.getAsJsonObject();
        }
        return new JsonObject();
    }

    private static JsonObject toJson(SculkPactConfig c) {
        JsonObject o = new JsonObject();
        o.addProperty("radius", c.radius);
        o.addProperty("maxGainPerTick", c.maxGainPerTick);
        o.addProperty("sameTypeStacking", c.sameTypeStacking);
        o.addProperty("alertDecayPerTick", c.alertDecayPerTick);
        o.addProperty("logUnknownEvents", c.logUnknownEvents);
        o.addProperty("debug", c.debug);
        o.addProperty("debugLogVibration", c.debugLogVibration);

        JsonObject punish = new JsonObject();
        punish.addProperty("enabled", c.punishEnabled);
        punish.addProperty("resetOnPunish", c.resetOnPunish);
        punish.addProperty("sonicBoomDamage", c.sonicBoomDamage);
        punish.addProperty("shriekRadius", c.shriekRadius);
        punish.addProperty("wardenDistance", c.wardenDistance);
        punish.addProperty("darknessDuration", c.darknessDuration);
        punish.addProperty("slownessDuration", c.slownessDuration);
        punish.addProperty("slownessAmplifier", c.slownessAmplifier);

        JsonObject thresholds = new JsonObject();
        thresholds.addProperty("low", c.thresholdLow);
        thresholds.addProperty("mid", c.thresholdMid);
        thresholds.addProperty("high", c.thresholdHigh);
        punish.add("thresholds", thresholds);

        JsonObject tiers = new JsonObject();
        tiers.add("low", tierJson(c.tierLowEnabled, c.tierLowIntensity));
        tiers.add("mid", tierJson(c.tierMidEnabled, c.tierMidIntensity));
        tiers.add("high", tierJson(c.tierHighEnabled, c.tierHighIntensity));
        punish.add("tiers", tiers);

        JsonObject warden = new JsonObject();
        warden.addProperty("enabled", c.wardenEnabled);
        punish.add("warden", warden);

        o.add("punish", punish);
        return o;
    }

    private static JsonObject tierJson(boolean enabled, float intensity) {
        JsonObject t = new JsonObject();
        t.addProperty("enabled", enabled);
        t.addProperty("intensity", intensity);
        return t;
    }

    private static int intField(JsonObject o, String key, int fallback) {
        JsonElement el = o.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        try {
            return el.getAsInt();
        } catch (Exception e) {
            return fallback;
        }
    }

    private static float floatField(JsonObject o, String key, float fallback) {
        JsonElement el = o.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        try {
            return el.getAsFloat();
        } catch (Exception e) {
            return fallback;
        }
    }

    private static boolean boolField(JsonObject o, String key, boolean fallback) {
        JsonElement el = o.get(key);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isBoolean()) {
            return fallback;
        }
        try {
            return el.getAsBoolean();
        } catch (Exception e) {
            return fallback;
        }
    }

    // ---- 振动折算访问器 ----

    public int radius() {
        return radius;
    }

    public int maxGainPerTick() {
        return maxGainPerTick;
    }

    /** <=0 表示不限；>=1 表示同一事件类型每 tick 最多累计多少次增益。 */
    public int sameTypeStacking() {
        return sameTypeStacking;
    }

    public float alertDecayPerTick() {
        return alertDecayPerTick;
    }

    public boolean logUnknownEvents() {
        return logUnknownEvents;
    }

    // ---- 惩罚访问器 ----

    public int thresholdLow() {
        return thresholdLow;
    }

    public int thresholdMid() {
        return thresholdMid;
    }

    public int thresholdHigh() {
        return thresholdHigh;
    }

    public boolean tierLowEnabled() {
        return tierLowEnabled;
    }

    public float tierLowIntensity() {
        return tierLowIntensity;
    }

    public boolean tierMidEnabled() {
        return tierMidEnabled;
    }

    public float tierMidIntensity() {
        return tierMidIntensity;
    }

    public boolean tierHighEnabled() {
        return tierHighEnabled;
    }

    public float tierHighIntensity() {
        return tierHighIntensity;
    }

    public boolean punishEnabled() {
        return punishEnabled;
    }

    public boolean wardenEnabled() {
        return wardenEnabled;
    }

    public boolean resetOnPunish() {
        return resetOnPunish;
    }

    public float sonicBoomDamage() {
        return sonicBoomDamage;
    }

    public int shriekRadius() {
        return shriekRadius;
    }

    public int wardenDistance() {
        return wardenDistance;
    }

    public int darknessDuration() {
        return darknessDuration;
    }

    public int slownessDuration() {
        return slownessDuration;
    }

    public int slownessAmplifier() {
        return slownessAmplifier;
    }

    public boolean debug() {
        return debug;
    }

    public boolean debugLogVibration() {
        return debugLogVibration;
    }
}
