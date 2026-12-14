// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.research;
//
// import net.minecraft.core.registries.BuiltInRegistries;
// import net.minecraft.resources.ResourceLocation;
// import net.minecraft.world.entity.Entity;
// import net.minecraft.world.item.ItemStack;
// import net.minecraft.world.level.block.Block;
// import net.minecraft.world.level.block.state.BlockState;
//
// public class ScanResult {
//     private ScanResultType type = ScanResultType.ITEM;
//     private ResourceLocation id;
//     private Entity entity;
//     private String phenomena;
//
//     public ScanResult ofItem(ItemStack itemStack) {
//         this.type = ScanResultType.ITEM;
//         this.id = BuiltInRegistries.ITEM.getKey(itemStack.getItem());
//         return this;
//     }
//
//     public ScanResult ofBlock(Block block) {
//         this.type = ScanResultType.BLOCK;
//         this.id = BuiltInRegistries.BLOCK.getKey(block);
//         return this;
//     }
//
//     public ScanResult ofBlock(BlockState blockState) {
//         this.type = ScanResultType.BLOCK;
//         this.id = BuiltInRegistries.BLOCK.getKey(blockState.getBlock());
//         return this;
//     }
//
//     public ScanResult ofEntity(Entity entity) {
//         this.type = ScanResultType.ENTITY;
//         this.entity = entity;
//         return this;
//     }
//
//     public ScanResult ofPhenomena(String phenomena) {
//         this.type = ScanResultType.PHENOMENA;
//         this.phenomena = phenomena;
//         return this;
//     }
//
//     @Override
//     public boolean equals(Object obj) {
//         if (obj instanceof ScanResult scanResult) {
//             if (this.type != scanResult.type) {
//                 return false;
//             }
//
//             if ((type == ScanResultType.ITEM || type == ScanResultType.BLOCK) && (this.id != scanResult.id)) {
//                 return false;
//             }
//
//             if (type == ScanResultType.ENTITY && !this.entity.is(scanResult.entity)) {
//                 return false;
//             }
//
//             return type != ScanResultType.PHENOMENA || this.phenomena.equals(scanResult.phenomena);
//         }
//         return true;
//     }
//
//     public enum ScanResultType {
//         ITEM,
//         BLOCK,
//         ENTITY,
//         PHENOMENA
//     }
// }
