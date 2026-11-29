package anticope.rejects.utils.seeds;

import com.seedfinding.mccore.version.MCVersion;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Seed {
    public static final List<String> MODERN_VERSIONS = List.of(
        "26.3", "26.2", "26.1.2", "26.1",
        "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.6", "1.21.5", "1.21.4", "1.21.3", "1.21.1"
    );

    private static final Pattern VERSION_TOKEN = Pattern.compile("(26\\.\\d+(?:\\.\\d+)?|1\\.\\d+(?:\\.\\d+)?)");

    public final Long seed;
    public final MCVersion version;
    public final String versionName;

    public Seed(Long seed, MCVersion version) {
        this(seed, version, version != null ? version.name : "26.3");
    }

    public Seed(Long seed, MCVersion version, String versionName) {
        this.seed = seed;
        if (version == null) {
            version = MCVersion.latest();
        }
        this.version = version;
        this.versionName = (versionName != null && !versionName.isBlank()) ? versionName : version.name;
    }

    public static String extractVersionString(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String trimmed = raw.trim();
        if (MODERN_VERSIONS.contains(trimmed) || MCVersion.fromString(trimmed) != null) {
            return trimmed;
        }
        Matcher matcher = VERSION_TOKEN.matcher(trimmed);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    public static boolean isModernVersion(String versionStr) {
        if (versionStr == null || versionStr.isBlank()) return false;
        String trimmed = versionStr.trim();
        return MODERN_VERSIONS.contains(trimmed) || trimmed.startsWith("26.") || trimmed.startsWith("1.21.");
    }

    public static MCVersion resolveMCVersion(String versionStr) {
        if (versionStr == null || versionStr.isBlank()) return null;
        String extracted = extractVersionString(versionStr);
        if (extracted == null) return null;
        MCVersion exact = MCVersion.fromString(extracted);
        if (exact != null) return exact;
        if (isModernVersion(extracted)) return MCVersion.latest();
        return null;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("seed", LongTag.valueOf(seed));
        tag.put("version", StringTag.valueOf(versionName));
        return tag;
    }

    public static Seed fromTag(CompoundTag tag) {
        long seedVal = tag.getLong("seed").orElse(0L);
        String verStr = tag.getString("version").orElse("");
        MCVersion resolved = resolveMCVersion(verStr);
        String displayVer = (verStr != null && !verStr.isBlank()) ? verStr : "26.3";
        return new Seed(seedVal, resolved != null ? resolved : MCVersion.latest(), displayVer);
    }

    public Component toText() {
        MutableComponent text = Component.literal(String.format("[%s%s%s] (%s)",
            ChatFormatting.GREEN,
            seed.toString(),
            ChatFormatting.WHITE,
            versionName
        ));
        text.setStyle(text.getStyle()
            .withClickEvent(new ClickEvent.CopyToClipboard(
                seed.toString()
            ))
            .withHoverEvent(new HoverEvent.ShowText(
                Component.literal("Copy to clipboard")
            ))
        );
        return text;
    }
}
