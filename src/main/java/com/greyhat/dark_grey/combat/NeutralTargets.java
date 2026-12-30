package com.greyhat.dark_grey.combat;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.*;
import com.greyhat.dark_grey.api.CombatTargeting;

/** Opt-in damage rules for the abyss book, corrosive rain and fission flasks. */
public final class NeutralTargets {
    private NeutralTargets(){}
    public static boolean canTarget(EntityPlayer shooter,EntityLivingBase target){
        if(shooter==null || !CombatTargeting.canDamage(shooter,target,false) || !target.isEntityAlive())return false;
        if(target instanceof EntityPlayer)return true;
        if(target instanceof EntityVillager || shooter.isOnSameTeam(target))return false;
        if(target instanceof EntityTameable && ((EntityTameable)target).isTamed())return false;
        if(target instanceof IEntityOwnable){
            IEntityOwnable pet=(IEntityOwnable)target;
            String owner=pet.func_152113_b();
            if((owner!=null && !owner.isEmpty()) || pet.getOwner()!=null)return false;
        }
        if(NpcRelation.type!=null && NpcRelation.type.isInstance(target))
            return NpcRelation.allowed(shooter,target);
        if(target instanceof EntityWolf || target instanceof EntityIronGolem || target instanceof IMob)return true;
        if(target instanceof EntityAnimal || target instanceof EntityWaterMob || target instanceof EntityAmbientCreature)
            return false;
        return target instanceof EntityCreature || target instanceof EntityLiving &&
            ((EntityLiving)target).getAttackTarget()==shooter;
    }

    // CustomNPC+ is optional. Cache reflection only, never cache a player's reputation.
    private static final class NpcRelation {
        static Class<?> type;
        static java.lang.reflect.Field faction;
        static java.lang.reflect.Method neutral,hostile,owner;
        static {
            try{
                type=Class.forName("noppes.npcs.entity.EntityNPCInterface",false,NeutralTargets.class.getClassLoader());
                faction=type.getField("faction");
                neutral=faction.getType().getMethod("isNeutralToPlayer",EntityPlayer.class);
                hostile=faction.getType().getMethod("isAggressiveToPlayer",EntityPlayer.class);
                owner=type.getMethod("getOwner");
            }catch(ReflectiveOperationException | LinkageError | SecurityException ignored){}
        }
        static boolean allowed(EntityPlayer shooter,EntityLivingBase target){
            if(owner==null || neutral==null || hostile==null)return false;
            try{
                if(owner.invoke(target)!=null)return false;
                Object f=faction.get(target);
                return f!=null && (Boolean.TRUE.equals(neutral.invoke(f,shooter)) ||
                    Boolean.TRUE.equals(hostile.invoke(f,shooter)));
            }catch(ReflectiveOperationException | LinkageError ignored){return false;}
        }
    }

}
