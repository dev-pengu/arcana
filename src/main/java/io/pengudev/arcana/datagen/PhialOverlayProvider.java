package io.pengudev.arcana.datagen;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.PhialItem;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

import com.google.common.hash.Hashing;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javax.imageio.ImageIO;

/**
 * Cuts the phial's essentia overlay, {@code textures/item/essentia_phial_overlay.png}, into one texture per amount:
 * the one for {@code n} units keeps the overlay's bottom {@code n} of {@link PhialItem#CAPACITY} shares of its rows.
 * Edit the overlay and run datagen to remake them.
 */
public class PhialOverlayProvider implements DataProvider {

    public static final String SOURCE = "item/essentia_phial_overlay";

    private final PackOutput output;

    public PhialOverlayProvider(PackOutput output) {
        this.output = output;
    }

    public static ResourceLocation texture(int amount) {
        return Constants.resource("item/phial/overlay_" + amount);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            BufferedImage source = read();
            List<Integer> rows = new ArrayList<>();
            for (int y = 0; y < source.getHeight(); y++) {
                for (int x = 0; x < source.getWidth(); x++) {
                    if ((source.getRGB(x, y) >>> 24) != 0) {
                        rows.add(y);
                        break;
                    }
                }
            }
            for (int amount = 1; amount <= PhialItem.CAPACITY; amount++) {
                int kept = Math.round((float) amount * rows.size() / PhialItem.CAPACITY);
                List<Integer> shown = rows.subList(rows.size() - kept, rows.size());
                BufferedImage cut = new BufferedImage(source.getWidth(), source.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
                for (int y : shown) {
                    for (int x = 0; x < source.getWidth(); x++) {
                        cut.setRGB(x, y, source.getRGB(x, y));
                    }
                }
                write(cache, cut, texture(amount));
            }
        });
    }

    private static BufferedImage read() {
        String path = "/assets/" + Constants.MOD_ID + "/textures/" + SOURCE + ".png";
        try (InputStream in = PhialOverlayProvider.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SuppressWarnings("deprecation")
    private void write(CachedOutput cache, BufferedImage image, ResourceLocation texture) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            byte[] data = bytes.toByteArray();
            Path path = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(texture.getNamespace())
                    .resolve("textures").resolve(texture.getPath() + ".png");
            cache.writeIfNeeded(path, data, Hashing.sha1().hashBytes(data));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String getName() {
        return "Phial overlays";
    }
}
