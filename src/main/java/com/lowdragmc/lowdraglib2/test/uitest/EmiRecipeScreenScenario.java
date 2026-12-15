package com.lowdragmc.lowdraglib2.test.uitest;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEventListener;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.integration.xei.emi.ModularUIEMIRecipe;
import com.lowdragmc.lowdraglib2.registry.RegistrationEnvironment;
import com.lowdragmc.lowdraglib2.registry.annotation.LDLRegisterClient;
import com.lowdragmc.lowdraglib2.test.xei.TestEMIPlugin;
import com.lowdragmc.lowdraglib2.uitest.ScenarioBuilder;
import com.lowdragmc.lowdraglib2.uitest.ScenarioOptions;
import com.lowdragmc.lowdraglib2.uitest.TestContext;
import com.lowdragmc.lowdraglib2.uitest.UIScenario;
import com.lowdragmc.lowdraglib2.uitest.input.Keys;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.screen.RecipeScreen;
import org.joml.Vector3f;

/** Exercises the optional EMI mixin against its real screen and the existing dev recipe. */
@LDLRegisterClient(name = "emi_recipe_screen", group = "ldlib2", registry = UIScenario.REGISTRY,
        modID = "emi", environment = RegistrationEnvironment.DEV_ONLY)
public final class EmiRecipeScreenScenario implements UIScenario {
    private ModularUI embeddedUI;
    private UIEventListener wheelListener;
    private int wheelEvents;
    private double horizontal;
    private double vertical;

    @Override
    public void configure(ScenarioOptions options) {
        options.tags("compat", "emi").defaultTimeoutMs(60_000).scenarioTimeoutMs(120_000);
    }

    @Override
    public void define(ScenarioBuilder s) {
        s.waitUntil("EMI has indexed the LDLib development recipe", ctx ->
                        EmiApi.getRecipeManager().getRecipe(LDLib2.id("/test_recipe")) instanceof ModularUIEMIRecipe)
                .step("the asynchronous EMI reload constructed and inspected its UI on the client thread", ctx -> {
                    var checks = TestEMIPlugin.threadChecks();
                    ctx.check("the real EMI registration ran on a worker", checks.registrationOffThread(),
                            true, checks.registrationOffThread());
                    ctx.check("the recipe UI provider completed on the client thread", checks.uiCreations() > 0,
                            "> 0", checks.uiCreations());
                    ctx.check("the ingredient callback completed on the client thread", checks.ingredientCollections() > 0,
                            "> 0", checks.ingredientCollections());
                    ctx.check("no recipe UI work escaped to the reload worker", checks.violation() == null,
                            null, checks.violation());
                })
                .step("open the real EMI recipe screen", ctx -> {
                    var recipe = (ModularUIEMIRecipe) EmiApi.getRecipeManager().getRecipe(LDLib2.id("/test_recipe"));
                    embeddedUI = recipe.getModularUI();
                    wheelEvents = 0;
                    wheelListener = event -> {
                        wheelEvents++;
                        horizontal = event.deltaX;
                        vertical = event.deltaY;
                    };
                    embeddedUI.ui.rootElement.addEventListener(UIEvents.MOUSE_WHEEL, wheelListener, true);
                    EmiApi.displayRecipe(recipe);
                })
                .awaitScreen(RecipeScreen.class)
                .waitUntil("the embedded recipe has rendered", ctx -> embeddedUI.getTickCounter() > 0
                        && embeddedUI.getWidth() > 0 && embeddedUI.getHeight() > 0)
                .check("EMI is showing the LDLib category", ctx ->
                        ((RecipeScreen) ctx.screen()).getFocusedCategory().getId().equals(LDLib2.id("test_category")))
                .screenshot("emi-recipe-open")
                .step("scroll down through the EMI screen", ctx -> scrollAndCheck(ctx, -1))
                .step("scroll up through the EMI screen", ctx -> scrollAndCheck(ctx, 1))
                .screenshot("emi-recipe-scrolled")
                .key(Keys.ESCAPE)
                .waitUntil("Escape closes the EMI recipe screen", ctx -> !(ctx.screen() instanceof RecipeScreen))
                .closeScreen()
                .check("the screen is closed", ctx -> ctx.screen() == null)
                .teardown("release the optional recipe listener and screen", ctx -> {
                    if (embeddedUI != null && wheelListener != null) {
                        embeddedUI.ui.rootElement.removeEventListener(UIEvents.MOUSE_WHEEL, wheelListener, true);
                    }
                    ctx.mc().setScreen(null);
                });
    }

    private void scrollAndCheck(TestContext ctx, double amount) {
        // RecipeScreen hosts a ModularUI but is not itself an IModularUIHolder. Synchronize its
        // hover as the synthetic driver does for ordinary holders, then send the real screen input.
        var point = embeddedUI.getLastDrawPose().transformPosition(new Vector3f(20, 60, 0));
        embeddedUI.refreshHoveredElementAtScreen(point.x, point.y);
        var before = wheelEvents;
        ctx.input().scroll(point.x, point.y, amount);
        ctx.check("one wheel event reached the embedded UI", wheelEvents == before + 1, before + 1, wheelEvents);
        ctx.check("1.20.1 has no horizontal wheel delta", horizontal == 0, 0, horizontal);
        ctx.check("the vertical wheel delta is preserved", vertical == amount, amount, vertical);
    }
}
