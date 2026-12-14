package com.github.tartaricacid.touhoulittlemaid.loot;

import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Loot function that locks the granted smart slab to the joining player. */
public final class SetInitMaidOwnerFunction extends LootItemConditionalFunction {
    public static final LootItemFunctionType TYPE = new LootItemFunctionType(new Serializer());

    private SetInitMaidOwnerFunction(LootItemCondition[] predicates) {
        super(predicates);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (stack.is(ModItems.SMART_SLAB_INIT)) {
            Entity entity = context.getParamOrNull(LootContextParams.THIS_ENTITY);
            if (entity instanceof Player player) {
                stack.getOrCreateTag().putUUID("InitMaidOwner", player.getUUID());
            }
        }
        return stack;
    }

    @Override
    public LootItemFunctionType getType() {
        return TYPE;
    }

    public static void register(ResourceLocation id) {
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.LOOT_FUNCTION_TYPE, id, TYPE);
    }

    private static final class Serializer extends LootItemConditionalFunction.Serializer<SetInitMaidOwnerFunction> {
        @Override
        public SetInitMaidOwnerFunction deserialize(JsonObject json, JsonDeserializationContext context,
                                                    LootItemCondition[] predicates) {
            return new SetInitMaidOwnerFunction(predicates);
        }
    }
}
