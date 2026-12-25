package io.pengudev.arcana.vis;

/**
 * How much less vis is spent, from any number of discounts. A discount is either
 * {@linkplain #additive additive}, added to the other additive discounts, or {@linkplain #multiplicative
 * multiplicative}, taken off what is left after them. A cost is scaled by {@code (1 - additive) * multiplier}, but
 * never below the {@linkplain #scale floor}, so no number of discounts makes vis free.
 *
 * <p>
 * E.g. two additive 10% discounts and a multiplicative 10% one: (1 - 0.2) x 0.9 = 0.72, 28% off.
 *
 * @param additive   the sum of the additive discounts, e.g. 0.2 for 20% off
 * @param multiplier the product of what each multiplicative discount leaves, e.g. 0.9 for 10% off
 */
public record VisDiscount(float additive, float multiplier) {

    /** No discount. */
    public static final VisDiscount NONE = new VisDiscount(0, 1);

    /** A discount added to the other additive ones; e.g. 0.05 for 5% off. */
    public static VisDiscount additive(float off) {
        return new VisDiscount(clamp(off), 1);
    }

    /** A discount taken off what the additive ones leave; e.g. 0.05 for 5% off. */
    public static VisDiscount multiplicative(float off) {
        return new VisDiscount(0, 1 - clamp(off));
    }

    /** Both discounts together. */
    public VisDiscount and(VisDiscount other) {
        return new VisDiscount(additive + other.additive, multiplier * other.multiplier);
    }

    /**
     * Returns what a cost is scaled by: {@code (1 - additive) * multiplier}, but at least {@code floor}, e.g. 0.1 for
     * never less than a tenth of the cost.
     */
    public float scale(float floor) {
        return Math.max(floor, (1 - additive) * multiplier);
    }

    private static float clamp(float off) {
        return Math.max(0, Math.min(1, off));
    }
}
