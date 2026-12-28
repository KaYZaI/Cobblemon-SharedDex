package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.pokedex.FormDexRecord;
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.pokemon.Gender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(value = FormDexRecord.class, remap = false)
public interface FormDexRecordAccessor {
    @Accessor("genders")
    Set<Gender> shareddex$getGenders();

    @Accessor("seenShinyStates")
    Set<String> shareddex$getSeenShinyStates();

    @Accessor("highestLevel")
    int shareddex$getHighestLevel();

    @Accessor("highestLevel")
    void shareddex$setHighestLevel(int highestLevel);

    @Accessor("knowledge")
    PokedexEntryProgress shareddex$getKnowledge();

    @Accessor("knowledge")
    void shareddex$setKnowledge(PokedexEntryProgress knowledge);
}
