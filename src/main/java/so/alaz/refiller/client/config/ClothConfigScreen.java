package so.alaz.refiller.client.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import so.alaz.refiller.client.ClientState;
import so.alaz.refiller.config.ClientConfig;
import so.alaz.refiller.config.ClientConfigManager;
import so.alaz.refiller.config.DepositPolicy;
import so.alaz.refiller.config.SortMode;
import so.alaz.refiller.config.SortScope;
import so.alaz.refiller.metrics.MetricsSwitch;
import so.alaz.refiller.network.RefillerPayloads.ServerHello;

/** Loaded only when Cloth Config is present. */
final class ClothConfigScreen {
    private ClothConfigScreen() {
    }

    static Screen create(Screen parent) {
        ClientConfig cfg = ClientConfigManager.get();
        ClientConfig d = new ClientConfig();
        ConfigBuilder builder = ConfigBuilder.create()
            .setParentScreen(parent)
            .setTitle(Component.translatable("text.config.refiller.title"))
            .setSavingRunnable(() -> {
                ClientConfigManager.save();
                MetricsSwitch.apply();
            });
        ConfigEntryBuilder e = builder.entryBuilder();

        ConfigCategory general = builder.getOrCreateCategory(Component.translatable("text.config.refiller.category.general"));
        general.addEntry(e.startBooleanToggle(key("enabled"), cfg.enabled).setDefaultValue(d.enabled)
            .setTooltip(tip("enabled")).setSaveConsumer(v -> cfg.enabled = v).build());
        general.addEntry(e.startBooleanToggle(key("showButtons"), cfg.showButtons).setDefaultValue(d.showButtons)
            .setTooltip(tip("showButtons")).setSaveConsumer(v -> cfg.showButtons = v).build());
        general.addEntry(e.startBooleanToggle(key("metrics"), cfg.metrics).setDefaultValue(d.metrics)
            .setTooltip(tip("metrics")).setSaveConsumer(v -> cfg.metrics = v).build());

        ConfigCategory quickStack = builder.getOrCreateCategory(Component.translatable("text.config.refiller.category.quickstack"));
        quickStack.addEntry(e.startTextDescription(serverLimits()).build());
        quickStack.addEntry(e.startIntSlider(key("range"), cfg.range, ClientConfig.MIN_RANGE, ClientConfig.MAX_RANGE)
            .setDefaultValue(d.range).setTooltip(tip("range")).setSaveConsumer(v -> cfg.range = v).build());
        quickStack.addEntry(e.startIntSlider(key("rangeY"), cfg.rangeY, ClientConfig.MIN_RANGE, ClientConfig.MAX_RANGE_Y)
            .setDefaultValue(d.rangeY).setTooltip(tip("rangeY")).setSaveConsumer(v -> cfg.rangeY = v).build());
        quickStack.addEntry(e.startBooleanToggle(key("ignoreHotbar"), cfg.ignoreHotbar).setDefaultValue(d.ignoreHotbar)
            .setTooltip(tip("ignoreHotbar")).setSaveConsumer(v -> cfg.ignoreHotbar = v).build());
        quickStack.addEntry(e.startEnumSelector(key("depositPolicy"), DepositPolicy.class, cfg.depositPolicy)
            .setDefaultValue(d.depositPolicy).setEnumNameProvider(v -> Component.translatable(((DepositPolicy) v).translationKey()))
            .setTooltip(tip("depositPolicy")).setSaveConsumer(v -> cfg.depositPolicy = v).build());

        ConfigCategory sorting = builder.getOrCreateCategory(Component.translatable("text.config.refiller.category.sorting"));
        sorting.addEntry(e.startEnumSelector(key("sortMode"), SortMode.class, cfg.sortMode)
            .setDefaultValue(d.sortMode).setEnumNameProvider(v -> Component.translatable(((SortMode) v).translationKey()))
            .setTooltip(tip("sortMode")).setSaveConsumer(v -> cfg.sortMode = v).build());
        sorting.addEntry(e.startEnumSelector(key("sortScope"), SortScope.class, cfg.sortScope)
            .setDefaultValue(d.sortScope).setEnumNameProvider(v -> Component.translatable(((SortScope) v).translationKey()))
            .setTooltip(tip("sortScope")).setSaveConsumer(v -> cfg.sortScope = v).build());
        sorting.addEntry(e.startBooleanToggle(key("enableDoubleClickSort"), cfg.enableDoubleClickSort)
            .setDefaultValue(d.enableDoubleClickSort).setTooltip(tip("enableDoubleClickSort"))
            .setSaveConsumer(v -> cfg.enableDoubleClickSort = v).build());
        sorting.addEntry(e.startBooleanToggle(key("enableMiddleClickSort"), cfg.enableMiddleClickSort)
            .setDefaultValue(d.enableMiddleClickSort).setTooltip(tip("enableMiddleClickSort"))
            .setSaveConsumer(v -> cfg.enableMiddleClickSort = v).build());

        ConfigCategory feedback = builder.getOrCreateCategory(Component.translatable("text.config.refiller.category.feedback"));
        feedback.addEntry(e.startBooleanToggle(key("playSound"), cfg.playSound).setDefaultValue(d.playSound)
            .setTooltip(tip("playSound")).setSaveConsumer(v -> cfg.playSound = v).build());
        feedback.addEntry(e.startBooleanToggle(key("showToast"), cfg.showToast).setDefaultValue(d.showToast)
            .setTooltip(tip("showToast")).setSaveConsumer(v -> cfg.showToast = v).build());
        return builder.build();
    }

    private static Component serverLimits() {
        ServerHello hello = ClientState.hello();
        if (hello == null) {
            return Component.translatable("text.config.refiller.server.none");
        }
        return Component.translatable("text.config.refiller.server.limits", hello.maxHorizontalRange(), hello.maxVerticalRange());
    }

    private static Component key(String name) {
        return Component.translatable("text.config.refiller." + name);
    }

    private static Component tip(String name) {
        return Component.translatable("text.config.refiller." + name + ".tooltip");
    }
}
