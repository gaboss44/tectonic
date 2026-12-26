package dev.worldgen.tectonic.worldgen.densityfunction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldgen.tectonic.Tectonic;
import dev.worldgen.tectonic.config.object.NoiseState;
import net.minecraft.core.Holder;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public record ConfigNoise(
    Holder<NormalNoise> noise,
    DensityFunction shiftX,
    DensityFunction shiftZ,
    double scale,
    double multiplier,
    double offset,
    boolean smootherScaling
) implements DensityFunction {
    public static final MapCodec<ConfigNoise> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("key").forGetter(df -> ""),
        NormalNoise.CODEC.fieldOf("noise").forGetter(ConfigNoise::noise),
        DensityFunction.CODEC.fieldOf("shift_x").forGetter(ConfigNoise::shiftX),
        DensityFunction.CODEC.fieldOf("shift_z").forGetter(ConfigNoise::shiftZ)
    ).apply(instance, ConfigNoise::create));

    public static ConfigNoise create(String key, Holder<NormalNoise> noise, DensityFunction shiftX, DensityFunction shiftZ) {
        NoiseState state = Tectonic.CONFIG.getState().getNoiseState(key);
        return new ConfigNoise(noise, shiftX, shiftZ, state.scale, state.multiplier, state.offset, state.smootherScaling);
    }

    @Override
    public DensitySampler compileSampler(DensityFunction.CompileContext context) {
        Noise sampler = context.createNoiseSampler(noise);
        return new Sampler(
            sampler,
            shiftX.compileSampler(context),
            shiftZ.compileSampler(context),
            scale,
            multiplier,
            offset,
            smootherScaling
        );
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction nextShiftX = rule.rewrite(shiftX);
        DensityFunction nextShiftZ = rule.rewrite(shiftZ);
        return nextShiftX == shiftX && nextShiftZ == shiftZ
            ? this
            : new ConfigNoise(noise, nextShiftX, nextShiftZ, scale, multiplier, offset, smootherScaling);
    }

    @Override
    public Interval range() {
        Interval noiseRange = noise.value().range();
        float a = noiseRange.min() * (float) multiplier + (float) offset;
        float b = noiseRange.max() * (float) multiplier + (float) offset;
        return Interval.of(Math.min(a, b), Math.max(a, b));
    }

    @Override
    public int domainAxes() {
        int axes = scale == 0.0 ? 0 : 5;
        return axes | shiftX.domainAxes() | shiftZ.domainAxes();
    }

    @Override
    public MapCodec<ConfigNoise> codec() {
        return DATA_CODEC;
    }

    private record Sampler(
        Noise noise,
        DensitySampler shiftX,
        DensitySampler shiftZ,
        double scale,
        double multiplier,
        double offset,
        boolean smootherScaling
    ) implements DensitySampler {
        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
        }

        @Override
        public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            double xShift = shiftX.sampleValue(context, blockX, blockY, blockZ);
            double zShift = shiftZ.sampleValue(context, blockX, blockY, blockZ);
            double x = smootherScaling ? (blockX + xShift) * scale : blockX * scale + xShift;
            double z = smootherScaling ? (blockZ + zShift) * scale : blockZ * scale + zShift;
            return (float) (noise.get(x, 0.0, z) * multiplier + offset);
        }
    }
}
