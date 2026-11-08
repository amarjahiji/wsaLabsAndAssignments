package com.webstore.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Prices {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Prices() {
    }

    /** Applies a percentage discount and rounds the result to cents. */
    public static BigDecimal applyDiscount(BigDecimal price, BigDecimal percentage) {
        if (percentage == null || percentage.signum() == 0) {
            return price.setScale(2, RoundingMode.HALF_UP);
        }
        return price.multiply(HUNDRED.subtract(percentage))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }
}
