// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.core.network;
//
// import net.minecraft.network.FriendlyByteBuf;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraftforge.network.NetworkEvent;
//
// import java.util.function.Supplier;
//
// public class ResearchCompletePacket {
//     private ResourceLocation researchKey;
//
//     public ResearchCompletePacket(ResourceLocation researchKey) {
//         this.researchKey = researchKey;
//     }
//
//     public void encode(FriendlyByteBuf buf) {
//         buf.writeResourceLocation(researchKey);
//     }
//
//     public void handle(Supplier<NetworkEvent.Context> ctx) {
//         // TODO write packet handler
//     }
//
//     public static ResearchCompletePacket decode(FriendlyByteBuf buf) {
//         ResourceLocation resourceLocation = buf.readResourceLocation();
//         return new ResearchCompletePacket(resourceLocation);
//     }
// }
