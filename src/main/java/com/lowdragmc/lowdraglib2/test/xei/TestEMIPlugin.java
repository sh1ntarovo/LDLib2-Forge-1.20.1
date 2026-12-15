package com.lowdragmc.lowdraglib2.test.xei;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.integration.xei.emi.EMIUIEvents;
import com.lowdragmc.lowdraglib2.integration.xei.emi.ModularUIEMIRecipe;
import com.lowdragmc.lowdraglib2.test.TestItem;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

public class TestEMIPlugin {
    // This plugin is registered only in Platform.isDevEnv(). The UI scenario checks these
    // observations so an exception caught by EMI cannot silently skip this regression.
    private static volatile int uiCreations;
    private static volatile int ingredientCollections;
    private static volatile boolean registrationOffThread;
    private static volatile String threadViolation;

    public static void register(EmiRegistry registry) {
        uiCreations = 0;
        ingredientCollections = 0;
        threadViolation = null;
        registrationOffThread = !Minecraft.getInstance().isSameThread();
        var category = new TestEmiRecipeCategory();
        registry.addCategory(category);
        registry.addRecipe(new TestEmiRecipe(category));
        registry.addWorkstation(category, EmiStack.of(TestItem.ITEM));
    }

    public record ThreadChecks(int uiCreations, int ingredientCollections,
                               boolean registrationOffThread, @Nullable String violation) {}

    public static ThreadChecks threadChecks() {
        return new ThreadChecks(uiCreations, ingredientCollections, registrationOffThread, threadViolation);
    }

    private static void requireClientThread(String operation) {
        if (!Minecraft.getInstance().isSameThread()) {
            threadViolation = operation + " ran on " + Thread.currentThread().getName();
            throw new IllegalStateException(threadViolation);
        }
    }

    private static ModularUI createRecipeUI(ModularUIEMIRecipe recipe) {
        requireClientThread("EMI UI provider");
        var mui = new TestRecipe().createModularUI();
        uiCreations++;
        mui.ui.rootElement.addEventListener(EMIUIEvents.RECIPE_INGREDIENT, event -> {
            requireClientThread("EMI ingredient callback");
            ingredientCollections++;
        }, true);
        return mui;
    }

    protected static class TestEmiRecipeCategory extends EmiRecipeCategory {
        public TestEmiRecipeCategory() {
            super(LDLib2.id("test_category"), EmiStack.of(TestItem.ITEM));
        }
    }

    protected static class TestEmiRecipe extends ModularUIEMIRecipe {
        @Getter
        protected TestEmiRecipeCategory category;

        public TestEmiRecipe(TestEmiRecipeCategory category) {
            super(TestEMIPlugin::createRecipeUI);
            this.category = category;
        }

        @Override
        public @Nullable ResourceLocation getId() {
            return LDLib2.id("/test_recipe");
        }

        @Override
        public int getDisplayWidth() {
            return TestRecipe.WIDTH;
        }

        @Override
        public int getDisplayHeight() {
            return TestRecipe.HEIGHT;
        }
    }
}
