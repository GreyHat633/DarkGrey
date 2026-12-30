package com.greyhat.dark_grey.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor.ArmorMaterial;
import net.minecraftforge.common.util.EnumHelper;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.item.ItemRPGAccessory;
import com.greyhat.dark_grey.item.ItemRPGAmmo;
import com.greyhat.dark_grey.item.ItemRPGArmor;
import com.greyhat.dark_grey.item.ItemRPGBow;
import com.greyhat.dark_grey.item.ItemRPGGun;
import com.greyhat.dark_grey.item.ItemRPGHoe;
import com.greyhat.dark_grey.item.ItemRPGLance;
import com.greyhat.dark_grey.item.ItemRPGScythe;
import com.greyhat.dark_grey.item.ItemRPGTool;
import com.greyhat.dark_grey.item.ItemRPGWeapon;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Loads RPG items from the global data manager and registers them in the game.
 *
 * <p>
 * Supports multiple item types mapped from Chinese Excel dropdown values to their
 * corresponding Minecraft item base classes. Each type inherits the vanilla
 * behavior of its base class (e.g. hoe tills, bow shoots arrows).
 * </p>
 */
public class RPGItemLoader {

    public static void loadItemsFromData() {
        try {
            Map<String, RPGItemDataManager.ItemConfig> configs = RPGItemDataManager.getInstance()
                .getAllConfigs();
            if (configs.isEmpty()) {
                DarkGrey.LOG.warn("No RPG items found in data manager during initialization.");
                return;
            }

            List<PendingItem> pendingItems = new ArrayList<>();
            for (Map.Entry<String, RPGItemDataManager.ItemConfig> entry : configs.entrySet()) {
                String id = entry.getKey();
                RPGItemDataManager.ItemConfig config = entry.getValue();

                if (!id.matches("[a-z0-9_]+")) {
                    throw new IllegalArgumentException("Invalid RPG item id: " + id);
                }
                if (GameRegistry.findItem(DarkGrey.MODID, id) != null) {
                    throw new IllegalStateException("Duplicate Forge item registration: " + DarkGrey.MODID + ":" + id);
                }

                String type = config.type;
                String texture = config.texture;
                String unlocalizedName = "dark_grey:" + id;

                Item.ToolMaterial toolMaterial = EnumHelper
                    .addToolMaterial("CUSTOM_" + id.toUpperCase(), 0, 100, 2.0F, 0.0F, 15);
                ArmorMaterial armorMaterial = EnumHelper.addArmorMaterial(
                    "CUSTOM_" + id.toUpperCase(),
                    10,
                    createArmorReductionAmounts(type, config.armor),
                    15);

                // Build components from JSON
                List<IRPGComponent> components = buildComponents(id, config);

                // Instantiate the correct container based on type
                Item rpgItem = createItemForType(type, id, toolMaterial, armorMaterial, components);

                if (rpgItem == null) {
                    throw new IllegalArgumentException("Unknown item type '" + type + "' for item " + id);
                }

                rpgItem.setUnlocalizedName(unlocalizedName);
                if (texture != null && !texture.isEmpty()) {
                    rpgItem.setTextureName(texture);
                }
                rpgItem.setCreativeTab(rpgItem instanceof ItemRPGArmor ? DarkGrey.armorTab : DarkGrey.creativeTab);
                rpgItem.setMaxStackSize(config.maxStackSize);
                pendingItems.add(new PendingItem(id, type, texture, rpgItem, components.size()));
            }

            // Nothing touches the Forge registry until every item and component has been constructed successfully.
            for (PendingItem pending : pendingItems) {
                GameRegistry.registerItem(pending.item, pending.id);

                // Auto-detect equipped texture for 3D rendering
                registerEquippedRenderer(pending.item, pending.id, pending.texture);

                DarkGrey.LOG.info(
                    "Registered RPG Item: " + pending.id
                        + " (type="
                        + pending.type
                        + ") with "
                        + pending.componentCount
                        + " components.");
            }
            RPGItemDataManager.getInstance()
                .freezeRegistry(configs);
        } catch (Exception e) {
            DarkGrey.LOG.error("Failed to load RPG items from Data Manager", e);
            throw new IllegalStateException("DarkGrey RPG registry initialization aborted before world load", e);
        }
    }

    private static final class PendingItem {

        private final String id;
        private final String type;
        private final String texture;
        private final Item item;
        private final int componentCount;

        private PendingItem(String id, String type, String texture, Item item, int componentCount) {
            this.id = id;
            this.type = type;
            this.texture = texture;
            this.item = item;
            this.componentCount = componentCount;
        }
    }

    /**
     * Creates the correct Item subclass based on the type string from Excel.
     */
    private static Item createItemForType(String type, String id, Item.ToolMaterial toolMaterial,
        ArmorMaterial armorMaterial, List<IRPGComponent> components) {
        if (type == null) return null;
        if (id.matches("scope_[1248]x"))return new com.greyhat.dark_grey.item.ItemSight(id,components);
        if (com.greyhat.dark_grey.item.ItemDepthGun.accepts(id))
            return new com.greyhat.dark_grey.item.ItemDepthGun(id,toolMaterial,components);
        if (com.greyhat.dark_grey.item.ItemDepthRelic.accepts(id))
            return new com.greyhat.dark_grey.item.ItemDepthRelic(id, toolMaterial, components);

        switch (type) {
            // —— Weapons ——
            case "大锤":
            case "hammer":
                return new com.greyhat.dark_grey.item.ItemRPGHammer(id, toolMaterial, components);

            case "剑":
            case "sword":
            case "Weapon": // backward compat
            case "weapon":
                return new ItemRPGWeapon(id, toolMaterial, components);

            // —— Lance ——
            case "\u957F\u67AA": // 长枪
            case "lance":
                return new ItemRPGLance(id, toolMaterial, components);

            // —— Wand ——
            case "\u6cd5\u6756": // 法杖
            case "wand":
                return new com.greyhat.dark_grey.item.ItemRPGWand(id, toolMaterial, components);

            // —— Scythe ——
            case "\u9570\u5200": // 镰刀
            case "scythe":
                return new ItemRPGScythe(id, toolMaterial, components);

            // —— Tools ——
            case "斧":
            case "axe":
                return new ItemRPGTool(id, toolMaterial, "axe", components);
            case "镐":
            case "pickaxe":
                return new ItemRPGTool(id, toolMaterial, "pickaxe", components);
            case "铲":
            case "shovel":
                return new ItemRPGTool(id, toolMaterial, "shovel", components);

            // —— Usable Item / Material ——
            case "道具":
            case "材料": // material
            case "material":
            case "usable_item":
                return new com.greyhat.dark_grey.item.ItemRPGUsableItem(id, components);

            // —— Hoe ——
            case "\u9504": // 锄
            case "hoe":
                return new ItemRPGHoe(id, toolMaterial, components);

            // —— Bow ——
            case "\u5F13": // 弓
            case "bow":
                return new ItemRPGBow(id, components);

            // —— Gun (铳) ——
            case "\u94F3": // 铳
            case "gun":
                return new ItemRPGGun(id, toolMaterial, components);

            // —— Ammo ——
            case "\u7BAD": // 箭
            case "arrow":
            case "\u5F39\u836F": // 弹药
            case "ammo":
                return new ItemRPGAmmo(id, components);

            // —— Armor —— (renderIndex: helmet/boots=0, chest/legs=1)
            case "\u5934\u76D4": // 头盔
            case "helmet":
            case "Armor": // backward compat (defaults to helmet)
            case "armor":
                return new ItemRPGArmor(id, armorMaterial, 0, 0, components);
            case "\u80F8\u7532": // 胸甲
            case "chestplate":
                return new ItemRPGArmor(id, armorMaterial, 1, 1, components);
            case "\u62A4\u817F": // 护腿
            case "leggings":
                return new ItemRPGArmor(id, armorMaterial, 1, 2, components);
            case "\u9774\u5B50": // 靴子
            case "boots":
                return new ItemRPGArmor(id, armorMaterial, 0, 3, components);

            // —— Accessory ——
            case "\u9970\u54C1": // 饰品
            case "accessory":
            case "Accessory": // backward compat
                return new ItemRPGAccessory(id, components);

            default:
                return null;
        }
    }

    private static int[] createArmorReductionAmounts(String type, int armor) {
        int[] amounts = new int[] { 0, 0, 0, 0 };
        int armorType = getArmorType(type);
        if (armorType >= 0) {
            amounts[armorType] = Math.max(0, Math.min(20, armor));
        }
        return amounts;
    }

    private static int getArmorType(String type) {
        if (type == null) return -1;
        if ("\u5934\u76D4".equals(type) || "helmet".equals(type) || "Armor".equals(type) || "armor".equals(type))
            return 0;
        if ("\u80F8\u7532".equals(type) || "chestplate".equals(type)) return 1;
        if ("\u62A4\u817F".equals(type) || "leggings".equals(type)) return 2;
        if ("\u9774\u5B50".equals(type) || "boots".equals(type)) return 3;
        return -1;
    }

    /**
     * Builds component instances from the JSON config's componentsJson array.
     */
    private static List<IRPGComponent> buildComponents(String itemId, RPGItemDataManager.ItemConfig config) {
        List<IRPGComponent> components = new ArrayList<>();
        if (config.componentsJson == null) return components;

        for (JsonElement compElem : config.componentsJson) {
            JsonObject compObj = compElem.getAsJsonObject();
            String compName = compObj.get("name")
                .getAsString();
            JsonObject params = compObj.has("params") ? compObj.getAsJsonObject("params") : new JsonObject();

            try {
                IRPGComponent comp = ComponentRegistry.create(compName, params);
                components.add(comp);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                    "Invalid component '" + compName + "' for RPG item '" + itemId + "'",
                    e);
            }
        }
        return components;
    }

    /**
     * Registers equipped (3D) texture renderer if an _equipped texture variant exists.
     */
    private static void registerEquippedRenderer(Item rpgItem, String id, String texture) {
        if (rpgItem instanceof ItemRPGBow) {
            DarkGrey.proxy.registerBowRenderer(rpgItem);
            DarkGrey.LOG.info("Bound custom bow renderer for " + id);
            return; // Don't use normal RPGItemRenderer for bows!
        }

        if (rpgItem instanceof ItemRPGGun) {
            DarkGrey.proxy.registerGunRenderer(rpgItem, id, texture);
            DarkGrey.LOG.info("Bound custom gun renderer for " + id);
            return; // Don't use normal RPGItemRenderer for guns!
        }

        if (!(rpgItem instanceof ItemRPGWeapon || rpgItem instanceof ItemRPGTool || rpgItem instanceof ItemRPGHoe)) {
            return;
        }

        boolean isScythe = rpgItem instanceof ItemRPGScythe;
        boolean isLance = rpgItem instanceof ItemRPGLance;

        String prefix = id;
        if (texture != null && !texture.isEmpty() && texture.contains(":")) {
            prefix = texture.substring(texture.indexOf(":") + 1);
        } else if (texture != null && !texture.isEmpty()) {
            prefix = texture;
        }

        String equippedName = prefix + "_equipped";
        String resourcePath = "/assets/dark_grey/textures/items/" + equippedName + ".png";

        boolean textureExists = RPGItemLoader.class.getResource(resourcePath) != null;
        if (!textureExists) {
            // Fallback for IDE environments where resources aren't synced to classpath yet
            java.io.File devFile = new java.io.File("src/main/resources" + resourcePath);
            if (devFile.exists()) {
                textureExists = true;
            }
        }

        if (textureExists) {
            if (isScythe) {
                DarkGrey.proxy.registerScytheRenderer(rpgItem, equippedName);
                DarkGrey.LOG.info("Bound custom scythe renderer for " + id + " using " + equippedName);
            } else if (isLance) {
                DarkGrey.proxy.registerLanceRenderer(rpgItem, equippedName);
                DarkGrey.LOG.info("Bound custom lance renderer for " + id + " using " + equippedName);
            } else if ("meteor".equals(id)) {
                DarkGrey.proxy.registerScaledItemRenderer(rpgItem, equippedName, 1.5F);
                DarkGrey.LOG.info("Bound custom 1.5x scaled 3D renderer for " + id + " using " + equippedName);
            } else if ("charred_fire_staff".equals(id)) {
                DarkGrey.proxy.registerAnimatedItemRenderer(rpgItem, equippedName, 6, 100);
                DarkGrey.LOG.info("Bound custom animated 3D renderer for " + id + " using " + equippedName);
            } else {
                DarkGrey.proxy.registerItemRenderer(rpgItem, equippedName);
                DarkGrey.LOG.info("Bound custom 3D renderer for " + id + " using " + equippedName);
            }
        } else if ("meteor".equals(id)) {
            DarkGrey.proxy.registerScaledItemRenderer(rpgItem, "meteor", 1.5F);
            DarkGrey.LOG.info("Bound custom 1.5x scaled 3D renderer for " + id + " using meteor");
        }
    }
}
