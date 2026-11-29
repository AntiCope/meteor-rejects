package anticope.rejects.commands;

import anticope.rejects.utils.seeds.Seed;
import anticope.rejects.utils.seeds.Seeds;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.seedfinding.mccore.version.MCVersion;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.utils.Utils;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Arrays;
import java.util.stream.Stream;

public class SeedCommand extends Command {
    private final static SimpleCommandExceptionType NO_SEED = new SimpleCommandExceptionType(Component.literal("No seed for current world saved."));
    private final static DynamicCommandExceptionType INVALID_VERSION = new DynamicCommandExceptionType(o ->
            Component.literal(o + " is not a valid Minecraft version."));

    public SeedCommand() {
        super("seed", "Get or set seed for the current world.");
    }

    @Override
    public void build(LiteralArgumentBuilder<ClientSuggestionProvider> builder) {
        builder.executes(ctx -> {
            Seed seed = Seeds.get().getSeed();
            if (seed == null) throw NO_SEED.create();
            info(seed.toText());
            return SINGLE_SUCCESS;
        });

        builder.then(literal("list").executes(ctx -> {
            Seeds.get().seeds.forEach((name, seed) -> {
                MutableComponent text = Component.literal(name + " ");
                text.append(seed.toText());
                info(text);
            });
            return SINGLE_SUCCESS;
        }));

        builder.then(literal("delete").executes(ctx -> {
            Seed seed = Seeds.get().getSeed();
            if (seed != null) {
                MutableComponent text = Component.literal("Deleted ");
                text.append(seed.toText());
                info(text);
            }
            Seeds.get().seeds.remove(Utils.getWorldName());
            return SINGLE_SUCCESS;
        }));

        builder.then(argument("seed", StringArgumentType.string()).executes(ctx -> {
            Seeds.get().setSeed(StringArgumentType.getString(ctx, "seed"));
            return SINGLE_SUCCESS;
        }));

        builder.then(argument("seed", StringArgumentType.string()).then(
            argument("version", StringArgumentType.word())
                .suggests((ctx, suggestionsBuilder) -> SharedSuggestionProvider.suggest(
                    Stream.concat(
                        Seed.MODERN_VERSIONS.stream(),
                        Arrays.stream(MCVersion.values()).map(MCVersion::toString)
                    ),
                    suggestionsBuilder
                ))
                .executes(ctx -> {
                    String seedStr = StringArgumentType.getString(ctx, "seed");
                    String versionStr = StringArgumentType.getString(ctx, "version");
                    if (Seed.resolveMCVersion(versionStr) == null) {
                        throw INVALID_VERSION.create(versionStr);
                    }
                    Seeds.get().setSeed(seedStr, versionStr);
                    return SINGLE_SUCCESS;
                })
        ));
    }

}
