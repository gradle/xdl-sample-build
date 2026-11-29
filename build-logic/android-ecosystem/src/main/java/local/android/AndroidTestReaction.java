package local.android;

import com.android.build.api.dsl.TestExtension;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.BasicDependencies;
import local.common.JvmSupport;

import java.util.List;

/**
 * The root's reaction of an {@link AndroidTest} project. It applies the {@code com.android.test} plugin of the Android
 * Gradle Plugin, and configures the properties of the {@code androidTest} block.
 */
public class AndroidTestReaction implements Reaction<AndroidTest, Project> {

    @Override
    public void on(AndroidTest data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("com.android.test");

        TestExtension android = context.getExtensions().getByType(TestExtension.class);

        String namespace = data.namespace().getOrNull();
        if (namespace != null) {
            android.setNamespace(namespace);
        }
        Integer compileSdk = data.compileSdk().getOrNull();
        if (compileSdk != null) {
            android.setCompileSdk(compileSdk);
        }
        android.getDefaultConfig().setMinSdk(data.minSdk().getOrElse(AndroidSupport.DEFAULT_MIN_ANDROID_SDK));
        Integer targetSdk = data.targetSdk().getOrNull();
        if (targetSdk != null) {
            android.getDefaultConfig().setTargetSdk(targetSdk);
        }

        android.setTargetProjectPath(data.targetProjectPath().get());

        int jdkVersion = data.jdkVersion().get();
        android.getCompileOptions().setSourceCompatibility(JavaVersion.toVersion(jdkVersion));
        android.getCompileOptions().setTargetCompatibility(JavaVersion.toVersion(jdkVersion));

        TestOptions options = data.testOptions().getOrNull();
        if (options != null) {
            android.getTestOptions().getUnitTests()
                    .setIncludeAndroidResources(options.includeAndroidResources().getOrElse(false));
            android.getTestOptions().getUnitTests()
                    .setReturnDefaultValues(options.returnDefaultValues().getOrElse(false));
        }

        BasicDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            JvmSupport.addDependencies(context, "implementation", dependencies.implementation().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
        }

        Boolean buildConfig = data.buildConfig().getOrNull();
        if (buildConfig != null) {
            android.getBuildFeatures().setBuildConfig(buildConfig);
        }
    }
}
