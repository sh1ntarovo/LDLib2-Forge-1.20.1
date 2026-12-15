package com.lowdragmc.lowdraglib2.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.*;

/** Converts XML component data to the native 1.20.1 item/fluid tag format. */
public final class LegacyComponents {
    private LegacyComponents() { }
    public static CompoundTag toTag(JsonObject components) {
        CompoundTag result=new CompoundTag();
        // A typed component takes precedence over overlapping legacy custom data, independent of JSON order.
        JsonElement custom = components.has("minecraft:custom_data") ? components.get("minecraft:custom_data") : components.get("custom_data");
        if (custom != null) {
            Tag tag = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, custom);
            if (!(tag instanceof CompoundTag compound)) throw new IllegalArgumentException("custom_data must be a compound");
            result.merge(compound);
        }
        for(var entry:components.entrySet()) {
            String id=entry.getKey();
            String key=id.startsWith("minecraft:")?id.substring(10):id;
            JsonElement value=entry.getValue();
            switch(key) {
                case "custom_data" -> { }
                case "custom_name", "item_name" -> display(result).putString("Name",value.toString());
                case "lore" -> {
                    ListTag lore=new ListTag();
                    for(JsonElement line:value.getAsJsonArray())lore.add(StringTag.valueOf(line.toString()));
                    display(result).put("Lore",lore);
                }
                case "damage" -> result.putInt("Damage",value.getAsInt());
                case "repair_cost" -> result.putInt("RepairCost",value.getAsInt());
                case "custom_model_data" -> result.putInt("CustomModelData",value.getAsInt());
                case "unbreakable" -> {
                    result.putBoolean("Unbreakable",true);
                    if(value.isJsonObject() && value.getAsJsonObject().has("show_in_tooltip") && !booleanValue(value.getAsJsonObject().get("show_in_tooltip")))hide(result,4);
                }
                case "enchantments", "stored_enchantments" -> {
                    JsonObject data=value.getAsJsonObject();
                    JsonObject levels=data.has("levels")?data.getAsJsonObject("levels"):data;
                    ListTag enchants=new ListTag();
                    for(var enchant:levels.entrySet()){
                        if(enchant.getKey().equals("show_in_tooltip"))continue;
                        CompoundTag tag=new CompoundTag();tag.putString("id",enchant.getKey());tag.putShort("lvl",enchant.getValue().getAsShort());enchants.add(tag);
                    }
                    result.put(key.equals("enchantments")?"Enchantments":"StoredEnchantments",enchants);
                    if(data.has("show_in_tooltip")&&!booleanValue(data.get("show_in_tooltip")))hide(result,key.equals("enchantments")?1:32);
                }
                case "dyed_color" -> {
                    int color=value.isJsonObject()?value.getAsJsonObject().get("rgb").getAsInt():value.getAsInt();
                    display(result).putInt("color",color);
                    if(value.isJsonObject()&&value.getAsJsonObject().has("show_in_tooltip")&&!booleanValue(value.getAsJsonObject().get("show_in_tooltip")))hide(result,64);
                }
                case "block_entity_data" -> result.put("BlockEntityTag",JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE,value));
                case "entity_data" -> result.put("EntityTag",JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE,value));
                case "block_state" -> result.put("BlockStateTag",JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE,value));
                case "hide_additional_tooltip" -> hide(result,32);
                case "hide_tooltip" -> hide(result,127);
                default -> throw new IllegalArgumentException("Component " + id + " has no native 1.20.1 representation; use the item's <nbt> data");
            }
        }
        return result;
    }
    /** Preserve the numeric/array tag types in NBT-backed custom and entity data while converting typed fields. */
    public static CompoundTag toTag(CompoundTag components) {
        CompoundTag converted = new CompoundTag();
        JsonObject json = new JsonObject();
        for (String id : components.getAllKeys()) {
            String key = id.startsWith("minecraft:") ? id.substring(10) : id;
            Tag value = components.get(id);
            switch (key) {
                case "custom_data" -> {
                    if (!(value instanceof CompoundTag data)) throw new IllegalArgumentException("custom_data must be a compound");
                    converted.merge(data.copy());
                }
                case "block_entity_data", "entity_data", "block_state" -> {
                    if (!(value instanceof CompoundTag)) throw new IllegalArgumentException(key + " must be a compound");
                }
                default -> json.add(id, NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, value));
            }
        }
        converted.merge(toTag(json));
        for (String id : components.getAllKeys()) {
            String key = id.startsWith("minecraft:") ? id.substring(10) : id;
            String target = switch (key) {
                case "block_entity_data" -> "BlockEntityTag";
                case "entity_data" -> "EntityTag";
                case "block_state" -> "BlockStateTag";
                default -> null;
            };
            if (target != null) converted.put(target, components.get(id).copy());
        }
        return converted;
    }
    private static boolean booleanValue(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() ? value.getAsInt() != 0 : value.getAsBoolean();
    }
    private static CompoundTag display(CompoundTag tag) {
        if(!tag.contains("display",Tag.TAG_COMPOUND))tag.put("display",new CompoundTag());
        return tag.getCompound("display");
    }
    private static void hide(CompoundTag tag,int mask){tag.putInt("HideFlags",tag.getInt("HideFlags")|mask);}
}
