package com.redkey.refiller.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.text.Text;

/**
 * Professional ModMenu integration for Refiller
 * Provides an in-game configuration GUI using Cloth Config
 */
public class ModMenuIntegration implements ModMenuApi {
    
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            RefillerConfig cfg = RefillerConfig.get();
            
            // Create config screen with title
            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Text.translatable("text.config.refiller.title"))
                    .setSavingRunnable(() -> {
                        ConfigManager.save();
                        System.out.println("[Refiller] Configuration saved via Mod Menu");
                    });
            
            ConfigEntryBuilder entryBuilder = builder.entryBuilder();
            
            // ===== GENERAL SETTINGS =====
            ConfigCategory general = builder.getOrCreateCategory(
                    Text.translatable("text.config.refiller.category.general")
            );
            
            general.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("text.config.refiller.enabled"),
                            cfg.enabled
                    )
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("text.config.refiller.enabled.tooltip"))
                    .setSaveConsumer(value -> cfg.enabled = value)
                    .build()
            );
            
            // ===== BEHAVIOR =====
            ConfigCategory behavior = builder.getOrCreateCategory(
                    Text.translatable("text.config.refiller.category.behavior")
            );
            
            behavior.addEntry(entryBuilder
                    .startIntSlider(
                            Text.translatable("text.config.refiller.range"),
                            cfg.range,
                            1,
                            16
                    )
                    .setDefaultValue(6)
                    .setTooltip(Text.translatable("text.config.refiller.range.tooltip"))
                    .setSaveConsumer(value -> cfg.range = value)
                    .build()
            );
            
            behavior.addEntry(entryBuilder
                    .startIntSlider(
                            Text.translatable("text.config.refiller.rangeY"),
                            cfg.rangeY,
                            1,
                            8
                    )
                    .setDefaultValue(3)
                    .setTooltip(Text.translatable("text.config.refiller.rangeY.tooltip"))
                    .setSaveConsumer(value -> cfg.rangeY = value)
                    .build()
            );
            
            behavior.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("text.config.refiller.ignoreHotbar"),
                            cfg.ignoreHotbar
                    )
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("text.config.refiller.ignoreHotbar.tooltip"))
                    .setSaveConsumer(value -> cfg.ignoreHotbar = value)
                    .build()
            );
            
            behavior.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("text.config.refiller.allowEmptyDeposit"),
                            cfg.allowEmptyDeposit
                    )
                    .setDefaultValue(false)
                    .setTooltip(Text.translatable("text.config.refiller.allowEmptyDeposit.tooltip"))
                    .setSaveConsumer(value -> cfg.allowEmptyDeposit = value)
                    .build()
            );
            
            // ===== FEEDBACK & UX =====
            ConfigCategory feedback = builder.getOrCreateCategory(
                    Text.translatable("text.config.refiller.category.feedback")
            );
            
            feedback.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("text.config.refiller.playSound"),
                            cfg.playSound
                    )
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("text.config.refiller.playSound.tooltip"))
                    .setSaveConsumer(value -> cfg.playSound = value)
                    .build()
            );
            
            feedback.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("text.config.refiller.showToast"),
                            cfg.showToast
                    )
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("text.config.refiller.showToast.tooltip"))
                    .setSaveConsumer(value -> cfg.showToast = value)
                    .build()
            );
            
            // Advanced/Future options (disabled/hidden for now)
            // Uncomment when implementing fallback functionality
            /*
            feedback.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("text.config.refiller.fallbackOpenContainerOnly"),
                            cfg.fallbackOpenContainerOnly
                    )
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("text.config.refiller.fallbackOpenContainerOnly.tooltip"))
                    .setSaveConsumer(value -> cfg.fallbackOpenContainerOnly = value)
                    .build()
            );
            */
            
            return builder.build();
        };
    }
}

