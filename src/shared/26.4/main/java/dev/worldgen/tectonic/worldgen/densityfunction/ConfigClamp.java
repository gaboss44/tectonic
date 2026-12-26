package dev.worldgen.tectonic.worldgen.densityfunction;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

import java.util.List;

public record ConfigClamp(DensityFunction input, DensityFunction min, DensityFunction max) implements DensityFunction {
    public static final MapCodec<ConfigClamp> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        DensityFunction.CODEC.fieldOf("input").forGetter(ConfigClamp::input),
        DensityFunction.CODEC.fieldOf("min").forGetter(ConfigClamp::min),
        DensityFunction.CODEC.fieldOf("max").forGetter(ConfigClamp::max)
    ).apply(instance, ConfigClamp::new));

    @Override
    public DensitySampler compileSampler(DensityFunction.CompileContext context) {
        return new Sampler(input.compileSampler(context), min.compileSampler(context), max.compileSampler(context));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction nextInput = rule.rewrite(input);
        DensityFunction nextMin = rule.rewrite(min);
        DensityFunction nextMax = rule.rewrite(max);
        return nextInput == input && nextMin == min && nextMax == max
            ? this
            : new ConfigClamp(nextInput, nextMin, nextMax);
    }

    @Override
    public Interval range() {
        return Interval.encapsulating(List.of(input.range(), min.range(), max.range()));
    }

    @Override
    public int domainAxes() {
        return input.domainAxes() | min.domainAxes() | max.domainAxes();
    }

    @Override
    public MapCodec<ConfigClamp> codec() {
        return DATA_CODEC;
    }

    private record Sampler(DensitySampler input, DensitySampler min, DensitySampler max) implements DensitySampler {
        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
        }

        @Override
        public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            float value = input.sampleValue(context, blockX, blockY, blockZ);
            float lower = min.sampleValue(context, blockX, blockY, blockZ);
            float upper = max.sampleValue(context, blockX, blockY, blockZ);
            return Math.min(Math.max(value, lower), upper);
        }
    }
}
