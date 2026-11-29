package local.android;

import com.android.build.api.dsl.CommonExtension;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension;
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag;

/**
 * The extension reaction of {@link Compose}. It applies the Compose compiler plugin, adds the Compose artifacts, and
 * configures the compiler. It runs after the root's reaction; see {@link local.common.PluginSupport#whenPluginApplied}.
 * The plugin that the root's reaction applies creates the {@code android} extension of the Android Gradle Plugin.
 */
public class ComposeReaction implements Reaction<Compose, Project> {

    // Deliberate: this BOM, with Compose 1.11, and not the 2026.08.00 BOM. Compose 1.11 compiles against
    // compileSdk 36, and Compose 1.12, in the 2026.08.00 BOM, requires compileSdk 37.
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

        // Robolectric reads the Android resources when it runs Compose tests as unit tests.
        android.getTestOptions().getUnitTests().setIncludeAndroidResources(true);

        linkComposeCompiler(data, context);
    }

    private static void linkComposeCompiler(Compose data, Project context) {
        ComposeCompilerGradlePluginExtension composeCompiler =
                context.getExtensions().getByType(ComposeCompilerGradlePluginExtension.class);

        String metricsDestination = data.metricsDestination().getOrNull();
        if (metricsDestination != null) {
            composeCompiler.getMetricsDestination()
                    .set(context.getLayout().getProjectDirectory().dir(metricsDestination));
        }
        String reportsDestination = data.reportsDestination().getOrNull();
        if (reportsDestination != null) {
            composeCompiler.getReportsDestination()
                    .set(context.getLayout().getProjectDirectory().dir(reportsDestination));
        }
        String stabilityConfigurationFile = data.stabilityConfigurationFile().getOrNull();
        if (stabilityConfigurationFile != null) {
            composeCompiler.getStabilityConfigurationFiles()
                    .add(context.getLayout().getProjectDirectory().file(stabilityConfigurationFile));
        }
        Boolean strongSkipping = data.strongSkipping().getOrNull();
        if (strongSkipping != null) {
            composeCompiler.getFeatureFlags().add(strongSkipping
                    ? ComposeFeatureFlag.StrongSkipping
                    : ComposeFeatureFlag.StrongSkipping.disabled());
        }
        Boolean nonSkippingGroupOptimization = data.nonSkippingGroupOptimization().getOrNull();
        if (nonSkippingGroupOptimization != null) {
            composeCompiler.getFeatureFlags().add(nonSkippingGroupOptimization
                    ? ComposeFeatureFlag.OptimizeNonSkippingGroups
                    : ComposeFeatureFlag.OptimizeNonSkippingGroups.disabled());
        }
        Boolean includeSourceInformation = data.includeSourceInformation().getOrNull();
        if (includeSourceInformation != null) {
            composeCompiler.getIncludeSourceInformation().set(includeSourceInformation);
        }
    }
}
