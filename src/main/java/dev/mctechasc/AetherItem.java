package dev.mctechasc;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

final class AetherItem extends Item {
    private static final CustomModelData LIQUID = new CustomModelData(1);
    private static final CustomModelData GAS = new CustomModelData(2);

    AetherItem(Properties properties) {
        super(properties);
    }

    List<ItemStack> inventoryForms() {
        return List.of(getDefaultInstance(), liquid(), inForm(GAS));
    }

    boolean isMatter(ItemStack stack) {
        return stack.is(this) && stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).value() == 0;
    }

    ItemStack liquid() {
        return inForm(LIQUID);
    }

    private ItemStack inForm(CustomModelData form) {
        ItemStack stack = getDefaultInstance();
        stack.set(DataComponents.CUSTOM_MODEL_DATA, form);
        return stack;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        int form = stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).value();
        if (form >= GAS.value()) {
            return getDescriptionId() + ".gas";
        }
        if (form == LIQUID.value()) {
            return getDescriptionId() + ".liquid";
        }
        return getDescriptionId();
    }
}
