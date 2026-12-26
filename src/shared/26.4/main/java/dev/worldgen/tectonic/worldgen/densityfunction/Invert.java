package dev.worldgen.tectonic.worldgen.densityfunction;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public record Invert(DensityFunction input) implements DensityFunction {
    public static final MapCodec<Invert> DATA_CODEC =
        DensityFunction.CODEC.fieldOf("argument").xmap(Invert::new, Invert::input);

    public static Invert create(DensityFunction input) {
        return new Invert(input);
    }

    public double transform(double value) {
        return 1.0 / value;
    }

    @Override
    public DensitySampler compileSampler(DensityFunction.CompileContext context) {
        return new Sampler(input.compileSampler(context));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction nextInput = rule.rewrite(input);
        return nextInput == input ? this : create(nextInput);
    }

    @Override
    public Interval range() {
        Interval inputRange = input.range();
        if (inputRange.isNaI()) return Interval.NaI;
        if (inputRange.min() <= 0.0F && inputRange.max() >= 0.0F) return Interval.INFINITE;
        float a = 1.0F / inputRange.min();
        float b = 1.0F / inputRange.max();
        return Interval.of(Math.min(a, b), Math.max(a, b));
    }

    @Override
    public int domainAxes() {
        return input.domainAxes();
    }

    @Override
    public MapCodec<Invert> codec() {
        return DATA_CODEC;
    }

    private record Sampler(DensitySampler input) implements DensitySampler {
        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
        }

        @Override
        public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            return (float) (1.0 / input.sampleValue(context, blockX, blockY, blockZ));
        }
    }
}
