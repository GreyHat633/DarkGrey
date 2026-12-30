package com.greyhat.dark_grey.item.meteor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class MeteorTrajectoryPredictor {

    public static class PredictionResult {

        public List<Vec3> path = new ArrayList<>();
        public Vec3 landingPoint = null;
        public boolean hitWall = false;
        public boolean hitCeiling = false;
    }

    public static PredictionResult predict(EntityPlayer player, Vec3 initialVelocity, int maxTicks) {
        PredictionResult result = new PredictionResult();
        World world = player.worldObj;

        // Copy initial state
        double posX = player.posX;
        double posY = player.boundingBox.minY + .05;
        double posZ = player.posZ;

        double motionX = initialVelocity.xCoord;
        double motionY = initialVelocity.yCoord;
        double motionZ = initialVelocity.zCoord;

        float width = player.width;
        float height = player.height;
        float eyeHeight = player.height * .61f;

        AxisAlignedBB boundingBox = AxisAlignedBB.getBoundingBox(
            posX - width / 2.0F,
            posY,
            posZ - width / 2.0F,
            posX + width / 2.0F,
            posY + height,
            posZ + width / 2.0F);

        // Start point emitted directly from the player's eye/view level
        result.path.add(Vec3.createVectorHelper(posX, posY + eyeHeight, posZ));

        for (int i = 0; i < maxTicks; i++) {
            double originalDx = motionX;
            double originalDy = motionY;
            double originalDz = motionZ;

            double dx = motionX;
            double dy = motionY;
            double dz = motionZ;

            // Get colliding boxes
            @SuppressWarnings("rawtypes")
            List collidingBoxes = world.getCollidingBoundingBoxes(player, boundingBox.addCoord(dx, dy, dz));

            // Clip Y
            for (Object boxObj : collidingBoxes) {
                AxisAlignedBB box = (AxisAlignedBB) boxObj;
                dy = box.calculateYOffset(boundingBox, dy);
            }
            boundingBox.offset(0, dy, 0);

            // Clip X
            for (Object boxObj : collidingBoxes) {
                AxisAlignedBB box = (AxisAlignedBB) boxObj;
                dx = box.calculateXOffset(boundingBox, dx);
            }
            boundingBox.offset(dx, 0, 0);

            // Clip Z
            for (Object boxObj : collidingBoxes) {
                AxisAlignedBB box = (AxisAlignedBB) boxObj;
                dz = box.calculateZOffset(boundingBox, dz);
            }
            boundingBox.offset(0, 0, dz);

            // Update pos
            posX = (boundingBox.minX + boundingBox.maxX) / 2.0D;
            posY = boundingBox.minY;
            posZ = (boundingBox.minZ + boundingBox.maxZ) / 2.0D;

            result.path.add(Vec3.createVectorHelper(posX, posY + eyeHeight, posZ));

            boolean collidedY = dy != originalDy;
            boolean collidedX = dx != originalDx;
            boolean collidedZ = dz != originalDz;
            boolean onGround = collidedY && originalDy < 0.0D;

            if (collidedX) {
                result.hitWall = true;
                motionX = 0.0D;
            }
            if (collidedZ) {
                result.hitWall = true;
                motionZ = 0.0D;
            }

            if (collidedY) {
                if (originalDy > 0) {
                    result.hitCeiling = true;
                }
                motionY = 0.0D;
            }

            if (onGround) {
                result.landingPoint = Vec3.createVectorHelper(posX, posY, posZ);
                // Connect the final eye-level point smoothly to the ground landing marker
                result.path.add(Vec3.createVectorHelper(posX, posY + 0.05D, posZ));
                break;
            }

            // Apply Minecraft standard living entity air physics
            motionY -= 0.08D;
            motionY *= 0.9800000190734863D;
            motionX *= 0.91F;
            motionZ *= 0.91F;
        }

        return result;
    }
}
