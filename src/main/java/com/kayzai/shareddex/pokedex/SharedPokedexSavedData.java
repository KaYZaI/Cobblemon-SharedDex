package com.kayzai.shareddex.pokedex;

import com.cobblemon.mod.common.api.pokedex.FormDexRecord;
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.api.pokedex.SpeciesDexRecord;
import com.cobblemon.mod.common.pokemon.Gender;
import com.kayzai.shareddex.SharedDexMod;
import com.kayzai.shareddex.mixin.FormDexRecordAccessor;
import com.kayzai.shareddex.mixin.SpeciesDexRecordAccessor;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class SharedPokedexSavedData extends SavedData {
    private static final String DATA_NAME = SharedDexMod.MOD_ID + "_pokedex";

    private static final SavedData.Factory<SharedPokedexSavedData> FACTORY =
            new SavedData.Factory<>(SharedPokedexSavedData::new, SharedPokedexSavedData::load, null);

    private final Map<ResourceLocation, SpeciesDexRecord> speciesRecords = new LinkedHashMap<>();

    public SharedPokedexSavedData() {
    }

    public static SharedPokedexSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public Map<ResourceLocation, SpeciesDexRecord> getSpeciesRecords() {
        return speciesRecords;
    }

    public SpeciesDexRecord getOrCreateSpeciesRecord(ResourceLocation speciesId) {
        return speciesRecords.computeIfAbsent(speciesId, id -> {
            SpeciesDexRecord record = new SpeciesDexRecord();
            record.setId(id);
            return record;
        });
    }

    /**
     * Registers a Pokemon directly into the global Pokedex as OWNED without firing player events.
     */
    public static boolean registerPokemonAsOwned(SharedPokedexSavedData sharedData, com.cobblemon.mod.common.pokemon.Pokemon pokemon) {
        if (sharedData == null || pokemon == null || pokemon.getSpecies() == null || pokemon.getForm() == null) {
            return false;
        }
        ResourceLocation speciesId = pokemon.getSpecies().getResourceIdentifier();
        SpeciesDexRecord record = sharedData.getOrCreateSpeciesRecord(speciesId);
        SpeciesDexRecordAccessor recordAcc = (SpeciesDexRecordAccessor) (Object) record;

        boolean changed = false;
        if (pokemon.getLevel() > recordAcc.shareddex$getHighestLevel()) {
            recordAcc.shareddex$setHighestLevel(pokemon.getLevel());
            changed = true;
        }
        if (recordAcc.shareddex$getAspects().addAll(pokemon.getAspects())) {
            changed = true;
        }

        String formName = pokemon.getForm().getName();
        String formKey = formName.toLowerCase(Locale.ROOT);
        FormDexRecord form = recordAcc.shareddex$getFormRecords().get(formKey);
        if (form == null) {
            form = record.getOrCreateFormRecord(formName);
            changed = true;
        }
        FormDexRecordAccessor formAcc = (FormDexRecordAccessor) (Object) form;
        if (pokemon.getGender() != null && formAcc.shareddex$getGenders().add(pokemon.getGender())) {
            changed = true;
        }
        String shinyState = pokemon.getShiny() ? "shiny" : "normal";
        if (formAcc.shareddex$getSeenShinyStates().add(shinyState)) {
            changed = true;
        }
        if (pokemon.getLevel() > formAcc.shareddex$getHighestLevel()) {
            formAcc.shareddex$setHighestLevel(pokemon.getLevel());
            changed = true;
        }
        if (formAcc.shareddex$getKnowledge() == null
                || PokedexEntryProgress.OWNED.ordinal() > formAcc.shareddex$getKnowledge().ordinal()) {
            formAcc.shareddex$setKnowledge(PokedexEntryProgress.OWNED);
            changed = true;
        }
        return changed;
    }

    /**
     * Merges source into target. Returns true if target gained any new information.
     */
    public static boolean mergeSpeciesRecord(SpeciesDexRecord target, SpeciesDexRecord source) {
        if (target == null || source == null) {
            return false;
        }
        SpeciesDexRecordAccessor targetAcc = (SpeciesDexRecordAccessor) (Object) target;
        SpeciesDexRecordAccessor sourceAcc = (SpeciesDexRecordAccessor) (Object) source;

        boolean changed = false;

        if (sourceAcc.shareddex$getHighestLevel() > targetAcc.shareddex$getHighestLevel()) {
            targetAcc.shareddex$setHighestLevel(sourceAcc.shareddex$getHighestLevel());
            changed = true;
        }

        if (targetAcc.shareddex$getAspects().addAll(sourceAcc.shareddex$getAspects())) {
            changed = true;
        }

        Map<String, FormDexRecord> targetForms = targetAcc.shareddex$getFormRecords();
        for (Map.Entry<String, FormDexRecord> entry : sourceAcc.shareddex$getFormRecords().entrySet()) {
            String formKey = entry.getKey().toLowerCase(Locale.ROOT);
            FormDexRecord sourceForm = entry.getValue();
            if (sourceForm == null) {
                continue;
            }

            FormDexRecord targetForm = targetForms.get(formKey);
            if (targetForm == null) {
                String formName = sourceForm.formName != null ? sourceForm.formName : entry.getKey();
                targetForm = target.getOrCreateFormRecord(formName);
                changed = true;
            }

            if (mergeFormRecord(targetForm, sourceForm)) {
                changed = true;
            }
        }

        return changed;
    }

    private static boolean mergeFormRecord(FormDexRecord target, FormDexRecord source) {
        FormDexRecordAccessor targetAcc = (FormDexRecordAccessor) (Object) target;
        FormDexRecordAccessor sourceAcc = (FormDexRecordAccessor) (Object) source;

        boolean changed = false;

        if (targetAcc.shareddex$getGenders().addAll(sourceAcc.shareddex$getGenders())) {
            changed = true;
        }

        if (targetAcc.shareddex$getSeenShinyStates().addAll(sourceAcc.shareddex$getSeenShinyStates())) {
            changed = true;
        }

        if (sourceAcc.shareddex$getHighestLevel() > targetAcc.shareddex$getHighestLevel()) {
            targetAcc.shareddex$setHighestLevel(sourceAcc.shareddex$getHighestLevel());
            changed = true;
        }

        PokedexEntryProgress sourceKnowledge = sourceAcc.shareddex$getKnowledge();
        PokedexEntryProgress targetKnowledge = targetAcc.shareddex$getKnowledge();
        if (sourceKnowledge != null && (targetKnowledge == null || sourceKnowledge.ordinal() > targetKnowledge.ordinal())) {
            targetAcc.shareddex$setKnowledge(sourceKnowledge);
            changed = true;
        }

        return changed;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag speciesTag = new CompoundTag();
        for (Map.Entry<ResourceLocation, SpeciesDexRecord> entry : speciesRecords.entrySet()) {
            speciesTag.put(entry.getKey().toString(), writeSpeciesRecord(entry.getValue()));
        }
        tag.put("SpeciesRecords", speciesTag);
        return tag;
    }

    private static SharedPokedexSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        SharedPokedexSavedData data = new SharedPokedexSavedData();
        if (!tag.contains("SpeciesRecords", Tag.TAG_COMPOUND)) {
            return data;
        }

        CompoundTag speciesTag = tag.getCompound("SpeciesRecords");
        for (String key : speciesTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) {
                continue;
            }
            SpeciesDexRecord record = readSpeciesRecord(id, speciesTag.getCompound(key));
            data.speciesRecords.put(id, record);
        }
        return data;
    }

    private static CompoundTag writeSpeciesRecord(SpeciesDexRecord record) {
        SpeciesDexRecordAccessor acc = (SpeciesDexRecordAccessor) (Object) record;
        CompoundTag tag = new CompoundTag();
        tag.putInt("HighestLevel", acc.shareddex$getHighestLevel());

        ListTag aspectsTag = new ListTag();
        for (String aspect : acc.shareddex$getAspects()) {
            aspectsTag.add(StringTag.valueOf(aspect));
        }
        tag.put("Aspects", aspectsTag);

        CompoundTag formsTag = new CompoundTag();
        for (Map.Entry<String, FormDexRecord> formEntry : acc.shareddex$getFormRecords().entrySet()) {
            formsTag.put(formEntry.getKey(), writeFormRecord(formEntry.getKey(), formEntry.getValue()));
        }
        tag.put("Forms", formsTag);
        return tag;
    }

    private static SpeciesDexRecord readSpeciesRecord(ResourceLocation id, CompoundTag tag) {
        SpeciesDexRecord record = new SpeciesDexRecord();
        record.setId(id);
        SpeciesDexRecordAccessor acc = (SpeciesDexRecordAccessor) (Object) record;
        acc.shareddex$setHighestLevel(tag.getInt("HighestLevel"));

        Set<String> aspects = acc.shareddex$getAspects();
        ListTag aspectsTag = tag.getList("Aspects", Tag.TAG_STRING);
        for (int i = 0; i < aspectsTag.size(); i++) {
            aspects.add(aspectsTag.getString(i));
        }

        CompoundTag formsTag = tag.getCompound("Forms");
        for (String formKey : formsTag.getAllKeys()) {
            CompoundTag formCompound = formsTag.getCompound(formKey);
            String formName = formCompound.contains("FormName", Tag.TAG_STRING)
                    ? formCompound.getString("FormName")
                    : formKey;
            FormDexRecord formRecord = record.getOrCreateFormRecord(formName);
            readFormRecord(formRecord, formCompound);
        }
        return record;
    }

    private static CompoundTag writeFormRecord(String fallbackKey, FormDexRecord form) {
        FormDexRecordAccessor acc = (FormDexRecordAccessor) (Object) form;
        CompoundTag tag = new CompoundTag();
        tag.putString("FormName", form.formName != null ? form.formName : fallbackKey);
        tag.putInt("HighestLevel", acc.shareddex$getHighestLevel());

        PokedexEntryProgress knowledge = acc.shareddex$getKnowledge();
        tag.putString("Knowledge", knowledge != null ? knowledge.name() : PokedexEntryProgress.UNREGISTERED.name());

        ListTag gendersTag = new ListTag();
        for (Gender gender : acc.shareddex$getGenders()) {
            gendersTag.add(StringTag.valueOf(gender.name()));
        }
        tag.put("Genders", gendersTag);

        ListTag shinyTag = new ListTag();
        for (String shinyState : acc.shareddex$getSeenShinyStates()) {
            shinyTag.add(StringTag.valueOf(shinyState));
        }
        tag.put("ShinyStates", shinyTag);
        return tag;
    }

    private static void readFormRecord(FormDexRecord form, CompoundTag tag) {
        FormDexRecordAccessor acc = (FormDexRecordAccessor) (Object) form;
        acc.shareddex$setHighestLevel(tag.contains("HighestLevel", Tag.TAG_INT) ? tag.getInt("HighestLevel") : -1);

        String knowledgeStr = tag.getString("Knowledge");
        try {
            acc.shareddex$setKnowledge(PokedexEntryProgress.valueOf(knowledgeStr));
        } catch (IllegalArgumentException ignored) {
            acc.shareddex$setKnowledge(PokedexEntryProgress.UNREGISTERED);
        }

        Set<Gender> genders = acc.shareddex$getGenders();
        ListTag gendersTag = tag.getList("Genders", Tag.TAG_STRING);
        for (int i = 0; i < gendersTag.size(); i++) {
            try {
                genders.add(Gender.valueOf(gendersTag.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }

        Set<String> shinyStates = acc.shareddex$getSeenShinyStates();
        ListTag shinyTag = tag.getList("ShinyStates", Tag.TAG_STRING);
        for (int i = 0; i < shinyTag.size(); i++) {
            shinyStates.add(shinyTag.getString(i));
        }
    }
}
