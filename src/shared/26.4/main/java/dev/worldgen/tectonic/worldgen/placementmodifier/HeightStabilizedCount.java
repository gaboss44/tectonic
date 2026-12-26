package dev.worldgen.tectonic.worldgen.placementmodifier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.function.Consumer;

public class HeightStabilizedCount implements PlacementModifier {
    public static final MapCodec<HeightStabilizedCount> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        VerticalAnchor.CODEC.fieldOf("max_y").forGetter(HeightStabilizedCount::maxY),
        ExtraCodecs.POSITIVE_FLOAT.fieldOf("count_per_section").forGetter(HeightStabilizedCount::countPerSection),
        Codec.BOOL.fieldOf("biased_to_bottom").forGetter(HeightStabilizedCount::favorBottom)
    ).apply(i, HeightStabilizedCount::new));

    private final VerticalAnchor maxY;
    private final float countPerSection;
    private final boolean biasedToBottom;

    public HeightStabilizedCount(VerticalAnchor maxY, float countPerSection, boolean biasedToBottom) {
        this.maxY = maxY;
        this.countPerSection = countPerSection;
        this.biasedToBottom = biasedToBottom;
    }

    public VerticalAnchor maxY() { return maxY; }
    public float countPerSection() { return countPerSection; }
    public boolean favorBottom() { return biasedToBottom; }

    @Override
    public void modify(PlacementContext context, RandomSource random, BlockPos pos, Consumer<BlockPos> output) {
        int maxY = this.maxY.resolveY(context.verticalAnchorContext());
        int minY = context.getMinY();
        int spanY = maxY - minY;
        if (spanY <= 0) return;
        int count = (int) Math.ceil((spanY / 16.0f) * this.countPerSection);
        for (int i = 0; i < count; i++) {
            int y;
            if (this.biasedToBottom) {
                int bound = Math.max(1, random.nextIntBetweenInclusive(spanY / 2, spanY));
                y = minY + random.nextInt(bound);
            } else {
                y = random.nextIntBetweenInclusive(minY, maxY);
            }
            output.accept(pos.atY(y));
        }
    }

    @Override
    public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> inputDomain) {
        return inputDomain;
    }

    @Override
    public MapCodec<HeightStabilizedCount> codec() {
        return CODEC;
    }
}
