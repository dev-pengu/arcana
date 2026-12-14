package io.pengudev.arcana.client;

import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.NetworkService.NetPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Client side packet logic, kept out of the packet classes so that they can be loaded on a dedicated server.
 * {@link NetworkService} hands every packet a client receives to {@link #handle}, only on a client.
 */
public class ClientPacketHandler {

  private static final Map<Class<?>, Consumer<?>> HANDLERS = new HashMap<>();

  static {

  }

  private static <T extends NetPacket> void on(Class<T> type, Consumer<T> handler) {
    HANDLERS.put(type, handler);
  }

  @SuppressWarnings("unchecked")
  public static void handle(NetPacket packet) {
    Consumer<NetPacket> handler = (Consumer<NetPacket>) HANDLERS.get(packet.getClass());
    if (handler == null) {
      throw new IllegalStateException("No client handler for " + packet.getClass().getSimpleName());
    }
    handler.accept(packet);
  }

  public static void checkHandlers() {
    for (Class<?> type : NetworkService.clientbound()) {
      if (!HANDLERS.containsKey(type)) {
        throw new IllegalStateException("No client handler for " + type.getSimpleName());
      }
    }
  }
}
