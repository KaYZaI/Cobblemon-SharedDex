package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.storage.PokemonStore;
import com.cobblemon.mod.common.pokemon.Pokemon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.HashMap;
import java.util.UUID;

@Mixin(value = PokemonStore.class, remap = false)
public interface PokemonStoreAccessor {
    @Accessor("pokemonByUuid")
    HashMap<UUID, Pokemon> shareddex$getPokemonByUuid();
}
