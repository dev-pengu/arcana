// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.addon;
//
// import java.lang.reflect.Constructor;
// import java.util.ArrayList;
// import java.util.LinkedHashSet;
// import java.util.List;
// import java.util.Map;
// import java.util.Objects;
// import java.util.Set;
// import net.minecraftforge.fml.ModList;
// import net.minecraftforge.forgespi.language.ModFileScanData;
// import org.apache.logging.log4j.LogManager;
// import org.apache.logging.log4j.Logger;
// import org.jetbrains.annotations.Nullable;
// import org.objectweb.asm.Type;
//
// public class AddonFinder {
//
//   private static final Logger LOGGER = LogManager.getLogger();
//   protected static Map<String, IArcanaAddon> modIdMap = null;
//
//   public static List<IArcanaAddon> getAddons() {
//     if (modIdMap == null) {
//       List<IArcanaAddon> addons = getInstances(ArcanaAddon.class, IArcanaAddon.class);
//       for (IArcanaAddon addon : addons) {
//         modIdMap.put(addon.addonModId(), addon);
//       }
//     }
//     return modIdMap.values().stream().toList();
//   }
//
//   @Nullable
//   public static IArcanaAddon getAddon(String modId) {
//     return modIdMap.get(modId);
//   }
//
//   @SuppressWarnings("SameParameterValue")
//   private static <T> List<T> getInstances(Class<?> annotationClass, Class<T> instanceClass) {
//     Type annotationType = Type.getType(annotationClass);
//     List<ModFileScanData> allScanData = ModList.get().getAllScanData();
//     Set<String> pluginClassNames = new LinkedHashSet<>();
//     for (ModFileScanData scanData : allScanData) {
//       Iterable<ModFileScanData.AnnotationData> annotations = scanData.getAnnotations();
//       for (ModFileScanData.AnnotationData a : annotations) {
//         if ( Objects.equals(a.annotationType(), annotationType)) {
//           pluginClassNames.add(a.memberName());
//         }
//       }
//     }
//     List<T> instances = new ArrayList<>();
//     for (String className : pluginClassNames) {
//       try {
//         Class<?> asmClass = Class.forName(className);
//         Class<? extends T> asmInstanceClass = asmClass.asSubclass(instanceClass);
//         Constructor<? extends T> constructor = asmInstanceClass.getDeclaredConstructor();
//         T instance = constructor.newInstance();
//         instances.add(instance);
//       } catch (ReflectiveOperationException | LinkageError e) {
//         LOGGER.error("Failed to load: {}", className, e);
//       }
//     }
//     return instances;
//   }
// }
