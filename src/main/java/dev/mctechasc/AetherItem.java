package dev.mctechasc;

import static dev.mctechasc.AetherForm.*;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

final class AetherItem extends Item {
    AetherItem(Properties properties) {
        super(properties);
    }

    List<ItemStack> inventoryForms() {
        return List.of(MATTER.stack(1), LIQUID.stack(1), GAS.stack(1));
    }

    boolean isMatter(ItemStack stack) {
        return stack.is(this) && stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).equals(MATTER.model);
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        int form = stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).value();
        if (form >= GAS.model.value()) {
            return getDescriptionId() + ".gas";
        }
        if (form == LIQUID.model.value()) {
            return getDescriptionId() + ".liquid";
        }
        return getDescriptionId();
    }
}
