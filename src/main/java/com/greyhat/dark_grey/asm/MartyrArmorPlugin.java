package com.greyhat.dark_grey.asm;

import java.util.Map;

import net.minecraft.launchwrapper.IClassTransformer;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

/**
 * 只对核子殉道者蓄力者接管防御和受伤，保留服务器的命中、难度、受击间隔和死亡流程。
 * 不修改护甲物品、药水、金心或可被其他攻击复用的 DamageSource。
 */
@IFMLLoadingPlugin.Name("DarkGreyMartyrArmor")
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions("com.greyhat.dark_grey.asm.")
@IFMLLoadingPlugin.SortingIndex(1001)
public final class MartyrArmorPlugin implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() { return new String[] { ArmorTransform.class.getName() }; }
    @Override
    public String getModContainerClass() { return null; }
    @Override
    public String getSetupClass() { return null; }
    @Override
    public void injectData(Map<String, Object> data) {}
    @Override
    public String getAccessTransformerClass() { return null; }

    public static final class ArmorTransform implements IClassTransformer, Opcodes {
        private static final String CAST = "com/greyhat/dark_grey/combat/MartyrCast";

        @Override
        public byte[] transform(String name, String transformedName, byte[] bytes) {
            if (bytes == null) return null;
            boolean armorSlot = "net.minecraft.inventory.ContainerPlayer$1".equals(transformedName);
            boolean playerInventory = "net.minecraft.inventory.ContainerPlayer".equals(transformedName);
            if (armorSlot || playerInventory || "net.minecraft.item.ItemArmor".equals(transformedName))
                return guardCape(bytes, armorSlot, playerInventory);
            boolean player = "net.minecraft.entity.player.EntityPlayer".equals(transformedName);
            boolean living = "net.minecraft.entity.EntityLivingBase".equals(transformedName);
            boolean world = "net.minecraft.world.World".equals(transformedName);
            boolean forge = "net.minecraftforge.common.ForgeHooks".equals(transformedName);
            boolean armor = "net.minecraftforge.common.ISpecialArmor$ArmorProperties".equals(transformedName);
            if (!player && !living && !forge && !armor && !world) return bytes;

            ClassReader reader = new ClassReader(bytes);
            ClassNode node = new ClassNode();
            reader.accept(node, 0);
            boolean changed = false;
            for (Object entry : node.methods) {
                MethodNode m = (MethodNode) entry;
                if (world) {
                    // Pause the update of an individually selected projectile or mob. Players
                    // retain their network and inventory ticks and are anchored by ClockStop.
                    if (named(m,"updateEntityWithOptionalForce","func_72866_a")
                        && m.desc.matches("\\(L[^;]+;Z\\)V") && (m.access & ACC_STATIC)==0) {
                        InsnList head=new InsnList();
                        LabelNode run=new LabelNode();
                        head.add(new VarInsnNode(ALOAD,1));
                        head.add(new MethodInsnNode(INVOKESTATIC,"com/greyhat/dark_grey/combat/ClockStop",
                            "skipUpdate","(Ljava/lang/Object;)Z",false));
                        head.add(new JumpInsnNode(IFEQ,run));
                        head.add(new InsnNode(RETURN));
                        head.add(run);
                        if(node.version>=V1_6) head.add(new FrameNode(F_SAME,0,null,0,null));
                        m.instructions.insert(head);
                        m.maxStack=Math.max(m.maxStack,1);
                        changed=true;
                    }
                    continue;
                }
                if ((player || living) == ((m.access & ACC_STATIC) != 0)) continue;
                if ((player || living) && named(m, "attackEntityFrom", "func_70097_a") && m.desc.matches("\\(L[^;]+;F\\)Z")) {
                    changed |= player ? patchImmunity(m) : patchEarlyDefense(m);
                    continue;
                }

                InsnList test = new InsnList();
                test.add(new VarInsnNode(ALOAD, 0));
                InsnList handled = new InsnList();
                if (player && named(m, "damageEntity", "func_70665_d") && m.desc.matches("\\(L[^;]+;F\\)V")) {
                    test.add(new VarInsnNode(ALOAD, 1));
                    test.add(new VarInsnNode(FLOAD, 2));
                    test.add(call("applyDirectHit", "(Ljava/lang/Object;Ljava/lang/Object;F)Z"));
                    handled.add(new InsnNode(RETURN));
                } else if (forge && "onLivingDeath".equals(m.name) && m.desc.matches("\\(L[^;]+;L[^;]+;\\)Z")) {
                    test.add(new VarInsnNode(ALOAD, 1));
                    test.add(call("claimDeath", "(Ljava/lang/Object;Ljava/lang/Object;)Z"));
                    returnZero(handled);
                } else if (armor && "ApplyArmor".equals(m.name) && m.desc.matches("\\(L[^;]+;\\[L[^;]+;L[^;]+;D\\)F")) {
                    test.add(call("isCharging", "(Ljava/lang/Object;)Z"));
                    handled.add(new VarInsnNode(DLOAD, 3));
                    handled.add(new InsnNode(D2F));
                    handled.add(new InsnNode(FRETURN));
                } else if ((player && named(m, "getTotalArmorValue", "func_70658_aO") && "()I".equals(m.desc))
                    || (forge && "getTotalArmorValue".equals(m.name) && m.desc.matches("\\(L[^;]+;\\)I"))
                    || (forge && "onLivingAttack".equals(m.name) && m.desc.matches("\\(L[^;]+;L[^;]+;F\\)Z"))) {
                    // 攻击事件可能先于实际扣血触发两次。只跳过取消攻击的入口，不在此计算伤害。
                    test.add(call("isCharging", "(Ljava/lang/Object;)Z"));
                    returnZero(handled);
                } else continue;

                LabelNode original = new LabelNode();
                test.add(new JumpInsnNode(IFEQ, original));
                test.add(handled);
                test.add(original);
                if (node.version >= V1_6) test.add(new FrameNode(F_SAME, 0, null, 0, null));
                m.instructions.insert(test);
                m.maxStack = Math.max(m.maxStack, 3);
                changed = true;
            }
            if (!changed) return bytes;
            ClassWriter writer = new ClassWriter(reader, 0);
            node.accept(writer);
            return writer.toByteArray();
        }

        // 1.7.10 的 Shift 转移和右键穿戴会绕开 Slot.isItemValid，必须在修改物品数量之前检查。
        private static byte[] guardCape(byte[] bytes, boolean slot, boolean shift) {
            ClassReader reader = new ClassReader(bytes);
            ClassNode node = new ClassNode();
            reader.accept(node, 0);
            for (Object entry : node.methods) {
                MethodNode m = (MethodNode) entry;
                if ((m.access & ACC_STATIC) != 0) continue;
                InsnList head = new InsnList();
                String owner = "com/greyhat/dark_grey/item/BannerSlots";
                if (slot && named(m, "isItemValid", "func_75214_a") && m.desc.matches("\\(L[^;]+;\\)Z")) {
                    head.add(new VarInsnNode(ALOAD, 0));
                    head.add(new MethodInsnNode(INVOKESTATIC, owner, "locked", "(Ljava/lang/Object;)Z", false));
                } else if (shift && named(m, "transferStackInSlot", "func_82846_b")
                    && m.desc.matches("\\(L[^;]+;I\\)L[^;]+;")) {
                    head.add(new VarInsnNode(ALOAD, 0));
                    head.add(new VarInsnNode(ALOAD, 1));
                    head.add(new VarInsnNode(ILOAD, 2));
                    head.add(new MethodInsnNode(INVOKESTATIC, owner, "blockShift",
                        "(Ljava/lang/Object;Ljava/lang/Object;I)Z", false));
                } else if (!slot && !shift && named(m, "onItemRightClick", "func_77659_a")
                    && m.desc.matches("\\(L[^;]+;L[^;]+;L[^;]+;\\)L[^;]+;")) {
                    head.add(new VarInsnNode(ALOAD, 1));
                    head.add(new VarInsnNode(ALOAD, 3));
                    head.add(new MethodInsnNode(INVOKESTATIC, owner, "conflict",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Z", false));
                } else continue;

                LabelNode allowed = new LabelNode();
                head.add(new JumpInsnNode(IFEQ, allowed));
                if (slot) returnZero(head);
                else {
                    if (shift) head.add(new InsnNode(ACONST_NULL));
                    else head.add(new VarInsnNode(ALOAD, 1));
                    head.add(new InsnNode(ARETURN));
                }
                head.add(allowed);
                if (node.version >= V1_6) head.add(new FrameNode(F_SAME, 0, null, 0, null));
                m.instructions.insert(head);
                m.maxStack = Math.max(m.maxStack, 3);
                ClassWriter writer = new ClassWriter(reader, 0);
                node.accept(writer);
                return writer.toByteArray();
            }
            return bytes;
        }

        private static boolean named(MethodNode m, String mcp, String srg) {
            return mcp.equals(m.name) || srg.equals(m.name);
        }

        private static MethodInsnNode call(String name, String desc) {
            return new MethodInsnNode(INVOKESTATIC, CAST, name, desc, false);
        }

        private static void returnZero(InsnList list) {
            list.add(new InsnNode(ICONST_0));
            list.add(new InsnNode(IRETURN));
        }

        private static boolean patchImmunity(MethodNode m) {
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (i.getOpcode() != GETFIELD) continue;
                FieldInsnNode field = (FieldInsnNode) i;
                if (!"disableDamage".equals(field.name) && !"field_75102_a".equals(field.name)) continue;
                InsnList filter = new InsnList();
                filter.add(new VarInsnNode(ALOAD, 0));
                filter.add(call("keepImmunity", "(ZLjava/lang/Object;)Z"));
                m.instructions.insert(i, filter);
                m.maxStack++;
                return true;
            }
            return false;
        }

        // 1.7.10 的防火药水和砸落物头盔减伤都早于受击间隔判定。沿用原版分支目标和栈帧。
        private static boolean patchEarlyDefense(MethodNode m) {
            AbstractInsnNode start = null;
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (i.getOpcode() == INVOKEVIRTUAL) {
                    String name = ((MethodInsnNode) i).name;
                    if ("isFireDamage".equals(name) || "func_76347_k".equals(name)) {
                        AbstractInsnNode load = i.getPrevious();
                        if (load instanceof VarInsnNode && load.getOpcode() == ALOAD && ((VarInsnNode) load).var == 1)
                            start = load;
                    }
                }
                if (start == null || i.getOpcode() != GETSTATIC) continue;
                String name = ((FieldInsnNode) i).name;
                if (!"fallingBlock".equals(name) && !"field_82729_p".equals(name)) continue;
                if (i.getNext() == null || i.getNext().getOpcode() != IF_ACMPNE) continue;
                JumpInsnNode noHelmet = (JumpInsnNode) i.getNext();
                InsnList guard = new InsnList();
                guard.add(new VarInsnNode(ALOAD, 0));
                guard.add(call("isCharging", "(Ljava/lang/Object;)Z"));
                guard.add(new JumpInsnNode(IFNE, noHelmet.label));
                m.instructions.insertBefore(start, guard);
                return true;
            }
            return false;
        }
    }
}
