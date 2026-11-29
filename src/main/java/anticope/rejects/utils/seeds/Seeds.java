package anticope.rejects.utils.seeds;

import java.util.HashMap;

import anticope.rejects.events.SeedChangedEvent;
import com.seedfinding.mccore.version.MCVersion;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class Seeds extends System<Seeds> {
    private static final Seeds INSTANCE = new Seeds();

    public HashMap<String, Seed> seeds = new HashMap<>();

    public Seeds() {
        super("seeds");
        init();
        load(MeteorClient.FOLDER);
    }

    public static Seeds get() {
        return INSTANCE;
    }

    public Seed getSeed() {
        if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
            String serverVer = mc.getSingleplayerServer().getServerVersion();
            String extracted = Seed.extractVersionString(serverVer);
            MCVersion version = Seed.resolveMCVersion(extracted != null ? extracted : serverVer);
            if (version == null) {
                version = MCVersion.latest();
            }
            String displayVer = extracted != null ? extracted : (serverVer != null && !serverVer.isBlank() ? serverVer : "26.3");
            return new Seed(mc.getSingleplayerServer().overworld().getSeed(), version, displayVer);
        }

        return seeds.get(Utils.getWorldName());
    }

    public void setSeed(String seed, MCVersion version) {
        setSeed(seed, version, version != null ? version.name : "26.3");
    }

    public void setSeed(String seed, MCVersion version, String versionName) {
        if (mc.hasSingleplayerServer()) return;

        long numSeed = toSeed(seed);
        seeds.put(Utils.getWorldName(), new Seed(numSeed, version, versionName));
        MeteorClient.EVENT_BUS.post(SeedChangedEvent.get(numSeed));
    }

    public void setSeed(String seed, String versionStr) {
        if (mc.hasSingleplayerServer()) return;

        String extracted = Seed.extractVersionString(versionStr);
        MCVersion resolved = Seed.resolveMCVersion(extracted != null ? extracted : versionStr);
        if (resolved == null) {
            sendInvalidVersionWarning(seed, versionStr);
            setSeed(seed, MCVersion.latest(), "26.3");
            return;
        }
        String displayVer = extracted != null ? extracted : versionStr.trim();
        setSeed(seed, resolved, displayVer);
    }

    public void setSeed(String seed) {
        if (mc.hasSingleplayerServer()) return;

        ServerData server = mc.getCurrentServer();
        String rawVer = server != null ? server.version.getString() : null;
        String extracted = Seed.extractVersionString(rawVer);
        MCVersion ver = Seed.resolveMCVersion(extracted != null ? extracted : rawVer);
        if (ver == null) {
            String targetVer = rawVer != null && !rawVer.isBlank() ? rawVer : "unknown";
            sendInvalidVersionWarning(seed, targetVer);
            setSeed(seed, MCVersion.latest(), "26.3");
            return;
        }
        setSeed(seed, ver, extracted != null ? extracted : ver.name);
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        seeds.forEach((key, seed) -> {
            if (seed == null) return;
            tag.put(key, seed.toTag());
        });
        return tag;
    }

    @Override
    public Seeds fromTag(CompoundTag tag) {
        tag.keySet().forEach(key -> {
            tag.getCompound(key).ifPresent(compound -> seeds.put(key, Seed.fromTag(compound)));
        });
        return this;
    }

    private static long toSeed(String inSeed) {
        try {
            return Long.parseLong(inSeed);
        } catch (NumberFormatException e) {
            return inSeed.strip().hashCode();
        }
    }

    private static void sendInvalidVersionWarning(String seed, String targetVer) {
        MutableComponent msg = Component.literal(String.format("Couldn't resolve minecraft version \"%s\". Using 26.3 instead. If you wish to change the version run: ", targetVer));
        String cmd = String.format("%sseed %s ", Config.get().prefix, seed);
        MutableComponent cmdText = Component.literal(cmd+"<version>");
        cmdText.setStyle(cmdText.getStyle()
            .withUnderlined(true)
            .withClickEvent(new ClickEvent.SuggestCommand(cmd))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal("run command")))
        );
        msg.append(cmdText);
        msg.setStyle(msg.getStyle()
            .withColor(ChatFormatting.YELLOW)
        );
        ChatUtils.sendMsg("Seed", msg);
    }
}
