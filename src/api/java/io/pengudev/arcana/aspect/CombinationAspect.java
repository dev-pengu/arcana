package io.pengudev.arcana.aspect;

import it.unimi.dsi.fastutil.Pair;
import java.util.function.Supplier;

public interface CombinationAspect extends Aspect {
  Pair<Supplier<Aspect>, Supplier<Aspect>> parts();

  default boolean isSinful() {
    return false;
  }
}
