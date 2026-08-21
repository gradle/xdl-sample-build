package org.gradle.experimental.android;

import com.android.build.api.dsl.CommonExtension;
import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Reacts to the {@code compose} extension on an android component: applies the
 * Compose compiler plugin and wires the BOM, tooling deps, and Robolectric resources.
 */
public class ComposeReaction implements Reaction<Compose, Project> {

    // Newest BOM whose compose line (1.11.x) compiles against SDK 36; the
    // 2026.08.00 BOM (compose 1.12) demands compileSdk 37.
    static final String COMPOSE_BOM = "androidx.compose:compose-bom:2026.06.01";

    @Override
    public void on(Compose data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.plugin.compose");
        CommonExtension android = AndroidSupport.androidExtension(context);
        android.getBuildFeatures().setCompose(true);

        var dependencies = context.getDependencies();
        dependencies.add("implementation", dependencies.platform(COMPOSE_BOM));
        dependencies.add("testImplementation", dependencies.platform(COMPOSE_BOM));
        dependencies.add("androidTestImplementation", dependencies.platform(COMPOSE_BOM));
        dependencies.add("implementation", "androidx.compose.ui:ui-tooling-preview");
        dependencies.add("debugImplementation", "androidx.compose.ui:ui-tooling");

        android.getTestOptions().getUnitTests().setIncludeAndroidResources(true);
    }
}
