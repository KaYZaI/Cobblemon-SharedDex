package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.pokedex.FormDexRecord;
import com.cobblemon.mod.common.api.pokedex.SpeciesDexRecord;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.Set;

@Mixin(value = SpeciesDexRecord.class, remap = false)
public interface SpeciesDexRecordAccessor {
    @Accessor("highestLevel")
    int shareddex$getHighestLevel();

    @Accessor("highestLevel")
    void shareddex$setHighestLevel(int highestLevel);

    @Accessor("aspects")
    Set<String> shareddex$getAspects();

    @Accessor("formRecords")
    Map<String, FormDexRecord> shareddex$getFormRecords();
}
