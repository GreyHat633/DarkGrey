package com.greyhat.dark_grey.client.render;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.block.BlockTideBloom;
import com.greyhat.dark_grey.network.PublicHarvest;
import cpw.mods.fml.common.eventhandler.*;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

public final class HarvestInput {
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)
    public void interact(PlayerInteractEvent e){
        if(e.action!=PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !e.world.isRemote ||
            e.entityPlayer!=Minecraft.getMinecraft().thePlayer || !(e.world.getBlock(e.x,e.y,e.z) instanceof BlockTideBloom))return;
        // Do not un-cancel the original interaction. Only request a ripe, server-approved world drop.
        DarkGrey.NETWORK.sendToServer(new PublicHarvest(e.entityPlayer.dimension,e.x,e.y,e.z));
    }
}