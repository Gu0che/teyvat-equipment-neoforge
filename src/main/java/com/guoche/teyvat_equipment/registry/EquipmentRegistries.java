package com.guoche.teyvat_equipment.registry;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinition;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.crafting.EnhancementRecipe;
import com.guoche.teyvat_equipment.crafting.RefinementRecipe;
import com.guoche.teyvat_equipment.crafting.WeaponSmithingRecipe;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.item.EquipmentSword;
import com.guoche.teyvat_equipment.item.EquipmentBow;
import com.guoche.teyvat_equipment.item.EquipmentCatalyst;
import com.guoche.teyvat_equipment.item.display.WeaponCatalogDisplay;
import com.guoche.teyvat_equipment.entity.IceLotus;
import com.guoche.teyvat_equipment.entity.IcePearl;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.StackDisplay;
import com.guoche.teyvat_equipment.state.PinesDisplay;
import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.LinkedHashMap;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceState;
import com.guoche.teyvat_equipment.entity.SandroneAttackEffect;
import com.guoche.teyvat_equipment.entity.TeaChair;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import com.guoche.teyvat_equipment.entity.BakeKurage;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.guoche.teyvat_equipment.entity.SourcewaterDroplet;
import com.guoche.teyvat_equipment.entity.PinesSword;
import com.guoche.teyvat_equipment.entity.FreedomWind;
import com.guoche.teyvat_equipment.entity.MistsplitterFrost;
import com.guoche.teyvat_equipment.entity.RaidenEffect;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class EquipmentRegistries {
    private static final String MOD_ID = TeyvatEquipment.MOD_ID;
    private static final List<WeaponAnimationFamily> CREATIVE_FAMILY_ORDER = List.of(
            WeaponAnimationFamily.SWORD, WeaponAnimationFamily.CLAYMORE, WeaponAnimationFamily.POLEARM,
            WeaponAnimationFamily.CATALYST, WeaponAnimationFamily.BOW);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TranscendenceState>> TRANSCENDENCE_STATE =
            COMPONENTS.registerComponentType("transcendence_state", builder -> builder.persistent(TranscendenceState.CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TranscendenceState.Motion>> TRANSCENDENCE_MOTION =
            COMPONENTS.registerComponentType("transcendence_motion", builder -> builder.networkSynchronized(
                    ByteBufCodecs.fromCodec(TranscendenceState.Motion.CODEC)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<StackDisplay>> DISPLAY =
            COMPONENTS.registerComponentType("combat_display", builder -> builder.networkSynchronized(StackDisplay.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PinesDisplay>> PINES_DISPLAY =
            COMPONENTS.registerComponentType("pines_display", builder -> builder.networkSynchronized(PinesDisplay.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RAIDEN_RESOLVE =
            COMPONENTS.registerComponentType("raiden_resolve", builder -> builder
                    .persistent(Codec.intRange(0, 60)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> DREAMSWORD_UNTIL =
            COMPONENTS.registerComponentType("dreamsword_until", builder -> builder.networkSynchronized(ByteBufCodecs.VAR_LONG));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> CRITICAL_HEAL_DISPLAY =
            COMPONENTS.registerComponentType("critical_heal_display", builder -> builder.networkSynchronized(ByteBufCodecs.VAR_LONG));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> SWITCH_BONUS_DISPLAY =
            COMPONENTS.registerComponentType("switch_bonus_display", builder -> builder.networkSynchronized(ByteBufCodecs.VAR_LONG));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENHANCEMENT =
            COMPONENTS.registerComponentType("enhancement_level", builder -> builder
                    .persistent(WeaponDefinition.ENHANCEMENT_LEVEL_CODEC).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WEAPON_XP_PICKUP_REMAINDER =
            COMPONENTS.registerComponentType("weapon_xp_pickup_remainder", builder -> builder.persistent(Codec.intRange(0, 99)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WEAPON_EXPERIENCE =
            COMPONENTS.registerComponentType("weapon_experience", builder -> builder
                    .persistent(Codec.intRange(0, Integer.MAX_VALUE)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> REFINEMENT =
            COMPONENTS.registerComponentType("refinement", builder -> builder
                    .persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<ResourceLocation, PlayerCombatState.Meters>>>
            PLAYER_METERS = ATTACHMENTS.register("player_combat_state", () ->
                    AttachmentType.<Map<ResourceLocation, PlayerCombatState.Meters>>builder(Map::of)
                            .serialize(PlayerCombatState.CODEC, state -> !state.isEmpty()).copyOnDeath().build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<ResourceLocation, Long>>> CRITICAL_HEAL_READY_AT =
            ATTACHMENTS.register("critical_heal_ready_at", () -> AttachmentType.<Map<ResourceLocation, Long>>builder(Map::of)
                    .serialize(Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG), state -> !state.isEmpty())
                    .copyOnDeath().build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<ResourceLocation, Long>>> SWITCH_BONUS_READY_AT =
            ATTACHMENTS.register("switch_bonus_ready_at", () -> AttachmentType.<Map<ResourceLocation, Long>>builder(Map::of)
                    .serialize(Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG), state -> !state.isEmpty())
                    .copyOnDeath().build());

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EnhancementRecipe>> ENHANCEMENT_RECIPE =
            RECIPES.register("enhancement", () -> WeaponSmithingRecipe.serializer(EnhancementRecipe.CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RefinementRecipe>> REFINEMENT_RECIPE =
            RECIPES.register("refinement", () -> WeaponSmithingRecipe.serializer(RefinementRecipe.CODEC));

    private static final Map<ResourceLocation, DeferredItem<Item>> WEAPONS = registerWeapons();
    private static final List<DeferredItem<ArmorItem>> DELIGHT_ARMOR = DelightArmor.registerItems(ITEMS);
    public static final DeferredItem<Item> ICE_VORTEX_BLADE =
            ITEMS.register("ice_vortex_blade", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> LIGHTFALL_BLADE =
            ITEMS.register("lightfall_blade", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> DREAM_ONE_VISUAL =
            ITEMS.register("dream_one_visual", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SKYWARD_BLADE = WEAPONS.get(WeaponDefinitions.SKYWARD_BLADE);
    public static final DeferredItem<Item> JADE_SPEAR = WEAPONS.get(WeaponDefinitions.JADE_SPEAR);
    public static final DeferredItem<Item> AMOS_BOW = WEAPONS.get(WeaponDefinitions.AMOS_BOW);
    public static final DeferredItem<Item> DULL_BLADE = WEAPONS.get(WeaponDefinitions.DULL_BLADE);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EQUIPMENT_TAB = TABS.register("teyvat_equipment",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.teyvat_equipment"))
                    .icon(() -> WeaponCatalogDisplay.icon(WEAPONS.get(WeaponDefinitions.MISTSPLITTER).toStack()))
                    .displayItems((params, output) -> {
                        WeaponDefinitions.entries().stream()
                                .sorted(Comparator.comparingInt((WeaponDefinitions.Entry entry) ->
                                                CREATIVE_FAMILY_ORDER.indexOf(entry.definition().animationFamily()))
                                        .thenComparingInt(entry -> entry.definition().stars()))
                                .forEachOrdered(entry -> output.accept(WEAPONS.get(entry.id()).get()));
                        DELIGHT_ARMOR.forEach(armor -> output.accept(armor.get()));
                    })
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<TeaChair>> TEA_CHAIR =
            ENTITIES.register("tea_chair", () -> EntityType.Builder.of(TeaChair::new, MobCategory.MISC)
                    .sized(.8F, .7F).clientTrackingRange(10).updateInterval(1).noSave().build("teyvat_equipment:tea_chair"));
    public static final DeferredHolder<EntityType<?>, EntityType<SandroneAttackEffect>> SANDRONE_ATTACK =
            ENTITIES.register("sandrone_attack", () -> EntityType.Builder.of(SandroneAttackEffect::new, MobCategory.MISC)
                    .sized(1, 1).clientTrackingRange(64).updateInterval(1).noSave().build("teyvat_equipment:sandrone_attack"));

    public static final DeferredHolder<EntityType<?>, EntityType<ElementalParticle>> ELEMENTAL_PARTICLE =
            ENTITIES.register("elemental_particle", () -> EntityType.Builder
                    .<ElementalParticle>of(ElementalParticle::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build(TeyvatEquipment.id("elemental_particle").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<IceLotus>> ICE_LOTUS =
            ENTITIES.register("ice_lotus", () -> EntityType.Builder
                    .of(IceLotus::new, MobCategory.MISC).sized(.85F, .65F).noSave()
                    .build(TeyvatEquipment.id("ice_lotus").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IcePearl>> ICE_PEARL =
            ENTITIES.register("ice_pearl", () -> EntityType.Builder
                    .of(IcePearl::new, MobCategory.MISC).sized(1.5F, 1.5F).updateInterval(1).noSave()
                    .build(TeyvatEquipment.id("ice_pearl").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RaidenEffect>> RAIDEN_EFFECT =
            ENTITIES.register("raiden_effect", () -> EntityType.Builder
                    .of(RaidenEffect::new, MobCategory.MISC).sized(1F, 2F).clientTrackingRange(10).updateInterval(2).noSave()
                    .build(TeyvatEquipment.id("raiden_effect").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MistsplitterFrost>> FROSTFLAKE_STORM =
            ENTITIES.register("frostflake_storm", () -> EntityType.Builder.of(MistsplitterFrost::new, MobCategory.MISC)
                    .sized(5F, 4F).clientTrackingRange(10).updateInterval(1).noSave()
                    .build(TeyvatEquipment.id("frostflake_storm").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MistsplitterFrost>> FROST_BLOOM =
            ENTITIES.register("frost_bloom", () -> EntityType.Builder.of(MistsplitterFrost::new, MobCategory.MISC)
                    .sized(6F, 3F).clientTrackingRange(8).updateInterval(20).noSave()
                    .build(TeyvatEquipment.id("frost_bloom").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FreedomWind>> WIND_UPDRAFT = wind("wind_updraft", 1, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<FreedomWind>> AUTUMN_FIELD = wind("autumn_field", 10, 3);
    public static final DeferredHolder<EntityType<?>, EntityType<PinesSword>> PINES_SWORD =
            ENTITIES.register("pines_sword", () -> EntityType.Builder
                    .of(PinesSword::new, MobCategory.MISC).sized(.8F, 2F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build(TeyvatEquipment.id("pines_sword").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SourcewaterDroplet>> SOURCEWATER_DROPLET =
            ENTITIES.register("sourcewater_droplet", () -> EntityType.Builder
                    .of(SourcewaterDroplet::new, MobCategory.MISC).sized(.25F, .25F).updateInterval(1).noSave()
                    .build(TeyvatEquipment.id("sourcewater_droplet").toString()));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TOME_SONIC_BOOM =
            PARTICLES.register("tome_sonic_boom", () -> new SimpleParticleType(false));
    public static final DeferredHolder<EntityType<?>, EntityType<BakeKurage>> BAKE_KURAGE =
            ENTITIES.register("bake_kurage", () -> EntityType.Builder
                    .of(BakeKurage::new, MobCategory.MISC).sized(.5F, .7F).noSave()
                    .build(TeyvatEquipment.id("bake_kurage").toString()));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> JADE_SONIC_BOOM =
            PARTICLES.register("jade_sonic_boom", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WIND_GUST =
            PARTICLES.register("wind_gust", () -> new SimpleParticleType(false));
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_BURST = sound("wind_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_SMASH = sound("wind_smash");
    public static final DeferredHolder<SoundEvent, SoundEvent> UPGRADE = sound("weapon_upgrade");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROST_WIND = sound("frost_wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROST_WIND_LOOP = sound("frost_wind_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFORM = sound("weapon_transform");
    public static final DeferredHolder<SoundEvent, SoundEvent> BURST_READY = sound("burst_ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARTICLE_SPAWN = sound("elemental_particle_spawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARTICLE_ABSORB = sound("elemental_particle_absorb");
    public static final DeferredHolder<Attribute, Attribute> ENERGY_RECHARGE =
            ATTRIBUTES.register("energy_recharge", () -> new RangedAttribute(
                    "attribute.teyvat_equipment.energy_recharge", 1, 0, 1024).setSyncable(true));

    private EquipmentRegistries() {
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
        DelightArmor.registerMaterials(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        PARTICLES.register(bus);
        ATTRIBUTES.register(bus);
        RECIPES.register(bus);
        bus.addListener(EquipmentRegistries::addPlayerAttributes);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) -> {
            event.put(ICE_LOTUS.get(), IceLotus.createMobAttributes().build());
            event.put(BAKE_KURAGE.get(), BakeKurage.createMobAttributes().add(Attributes.MAX_HEALTH, 1)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0).build());
        });
    }

    private static Map<ResourceLocation, DeferredItem<Item>> registerWeapons() {
        var weapons = new LinkedHashMap<ResourceLocation, DeferredItem<Item>>();
        for (var entry : WeaponDefinitions.entries()) {
            var definition = entry.definition();
            var item = switch (definition.animationFamily()) {
                case SWORD, POLEARM, CLAYMORE -> ITEMS.<Item>register(entry.id().getPath(), () -> new EquipmentSword(definition));
                case BOW -> ITEMS.<Item>register(entry.id().getPath(), () -> new EquipmentBow(definition));
                case CATALYST -> ITEMS.<Item>register(entry.id().getPath(), () -> new EquipmentCatalyst(definition));
                case NONE -> throw new IllegalStateException("Missing weapon family for " + entry.id());
            };
            weapons.put(entry.id(), item);
        }
        return Map.copyOf(weapons);
    }

    private static void addPlayerAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, ENERGY_RECHARGE);
    }

    private static DeferredHolder<EntityType<?>, EntityType<FreedomWind>> wind(String name, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(FreedomWind::new, MobCategory.MISC)
                .sized(width, height).clientTrackingRange(10).updateInterval(1).noSave()
                .build(TeyvatEquipment.id(name).toString()));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(TeyvatEquipment.id(name)));
    }
}
