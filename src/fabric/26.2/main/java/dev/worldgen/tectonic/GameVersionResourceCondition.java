package dev.worldgen.tectonic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.RegistryOps;

import java.util.List;
import java.util.Optional;

/** Version-aware gate for Tectonic's data-pack overlays. */
public record GameVersionResourceCondition(
    String prefix,
    Optional<String> configKey,
    List<String> requiredMods,
    List<String> anyMods
) implements ResourceCondition {
    public static final MapCodec<GameVersionResourceCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("prefix").forGetter(GameVersionResourceCondition::prefix),
        Codec.STRING.optionalFieldOf("config_key").forGetter(GameVersionResourceCondition::configKey),
        Codec.STRING.listOf().optionalFieldOf("required_mods", List.of()).forGetter(GameVersionResourceCondition::requiredMods),
        Codec.STRING.listOf().optionalFieldOf("any_mods", List.of()).forGetter(GameVersionResourceCondition::anyMods)
    ).apply(instance, GameVersionResourceCondition::new));

    public static final ResourceConditionType<GameVersionResourceCondition> TYPE =
        ResourceConditionType.create(Tectonic.id("game_version"), CODEC);

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(RegistryOps.RegistryInfoLookup lookup) {
        String gameVersion = FabricLoader.getInstance().getModContainer("minecraft")
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("");
        if (!gameVersion.startsWith(this.prefix)) return false;
        if (this.configKey.isPresent() && !Tectonic.CONFIG.getState().test(this.configKey.get())) return false;
        for (String mod : this.requiredMods) {
            if (!FabricLoader.getInstance().isModLoaded(mod)) return false;
        }
        if (!this.anyMods.isEmpty() && this.anyMods.stream().noneMatch(FabricLoader.getInstance()::isModLoaded)) return false;
        return true;
    }
}
