package dev.mctechasc;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

public enum AetherForm {
    MATTER(0), LIQUID(1), GAS(2);

    final CustomModelData model;

    AetherForm(int model) {
        this.model = new CustomModelData(model);
    }

    public ItemStack stack(int count) {
        var stack = new ItemStack(ComputerUpload.AETHER.get(), count);
        if (this != MATTER) stack.set(DataComponents.CUSTOM_MODEL_DATA, model);
        return stack;
    }
}
