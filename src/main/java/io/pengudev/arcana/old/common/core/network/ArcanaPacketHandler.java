// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core.network;
//
// import io.pengudev.arcana.ArcanaMod;
// import net.minecraftforge.network.NetworkRegistry;
// import net.minecraftforge.network.simple.SimpleChannel;
//
// public class ArcanaPacketHandler {
//     private static final String PROTOCOL_VERSION = "1";
//     public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(ArcanaMod.rl("main"),
//             () -> PROTOCOL_VERSION,
//             PROTOCOL_VERSION::equals,
//             PROTOCOL_VERSION::equals);
//     private static int nextId = 0;
//
//     public static void init() {
//         INSTANCE.registerMessage(
//                 getNextId(),
//                 ResearchCompletePacket.class,
//                 ResearchCompletePacket::encode,
//                 ResearchCompletePacket::decode,
//                 ResearchCompletePacket::handle);
//     }
//
//     private static int getNextId() {
//         return nextId++;
//     }
// }
