package com.kayzai.shareddex.command;

import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.kayzai.shareddex.pc.GlobalPCManager;
import com.kayzai.shareddex.pokedex.SharedPokedexManager;
import com.kayzai.shareddex.pokedex.SharedPokedexSavedData;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class SharedDexCommands {
    private SharedDexCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shareddex")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            MinecraftServer server = ctx.getSource().getServer();
                            int speciesCount = SharedPokedexSavedData.get(server).getSpeciesRecords().size();
                            PCStore globalPc = GlobalPCManager.getGlobalPC(server);
                            int count = 0;
                            for (Pokemon ignored : globalPc) {
                                count++;
                            }
                            final int pokemonCount = count;
                            int boxCount = globalPc.getBoxes().size();
                            int observers = GlobalPCManager.getActiveViewerCount(server);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable(
                                            "cobblemon_shareddex.command.info",
                                            speciesCount,
                                            pokemonCount,
                                            boxCount,
                                            observers
                                    ),
                                    false
                            );
                            return 1;
                        }))
                .then(Commands.literal("resync")
                        .executes(ctx -> {
                            MinecraftServer server = ctx.getSource().getServer();
                            PCStore globalPc = GlobalPCManager.getGlobalPC(server);
                            int totalSpecies = SharedPokedexManager.resyncAllOnlinePlayers(server, globalPc);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("cobblemon_shareddex.command.resync", totalSpecies),
                                    true
                            );
                            return 1;
                        }))
        );
    }
}
