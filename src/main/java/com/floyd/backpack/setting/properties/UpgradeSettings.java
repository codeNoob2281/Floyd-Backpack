package com.floyd.backpack.setting.properties;

import ch.jalu.configme.Comment;
import ch.jalu.configme.properties.BooleanProperty;
import ch.jalu.configme.properties.ListProperty;
import ch.jalu.configme.properties.StringProperty;
import ch.jalu.configme.properties.types.PrimitivePropertyType;
import com.floyd.core.settings.PluginSettingsHolder;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import static ch.jalu.configme.properties.PropertyInitializer.newProperty;

@Component
public class UpgradeSettings implements PluginSettingsHolder {

    @Comment("Whether backpack upgrade is enabled")
    public static @NotNull BooleanProperty ENABLED = newProperty("upgrade.enabled", true);

    @Comment("Placeholder item material for locked slots")
    public static @NotNull StringProperty PLACEHOLDER_MATERIAL = newProperty("upgrade.placeholder-item.material", "GRAY_STAINED_GLASS_PANE");

    @Comment("Placeholder material for slots unlockable at next level")
    public static @NotNull StringProperty PLACEHOLDER_NEXT_LEVEL_MATERIAL = newProperty("upgrade.placeholder-item.next-level-material", "LIME_STAINED_GLASS_PANE");

    @Comment("The number of backpack slots corresponding to each level, with index 0 representing level 1. The list length defines the maximum level, and the last entry is the capacity cap.")
    public static @NotNull ListProperty<Integer> LEVELS = new ListProperty<>("upgrade.levels", PrimitivePropertyType.INTEGER, 15, 25, 35, 53, 65, 73, 128, 156, 256, 516);

    @Comment("Cost (economy) to upgrade FROM level (index+1) TO level (index+2). Index 0 = cost to upgrade from L1 to L2. Length must be (number of levels) - 1")
    public static @NotNull ListProperty<Long> UPGRADE_COSTS = new ListProperty<>("upgrade.costs", PrimitivePropertyType.LONG,
            5000L, 16000L, 46000L, 51000L, 58000L, 67500L, 71200L, 184000L, 292000L);
}
