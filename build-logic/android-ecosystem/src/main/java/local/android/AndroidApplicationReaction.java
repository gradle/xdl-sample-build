package local.android;

import com.android.build.api.dsl.ApplicationExtension;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;

import java.util.List;

/**
 * The root's reaction of an {@link AndroidApplication} project. It applies the {@code com.android.application} plugin
 * of the Android Gradle Plugin (AGP). It configures the properties of the {@code androidApplication} block, and
 * {@code targetSdk}, which only an application uses. The trait reaction {@link AndroidSoftwareReaction} configures
 * the properties of {@link AndroidSoftware} when this reaction applies the plugin.
 */
public class AndroidApplicationReaction implements Reaction<AndroidApplication, Project> {

    @Override
    public void on(AndroidApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("com.android.application");

        ApplicationExtension android = context.getExtensions().getByType(ApplicationExtension.class);

        AndroidDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            JvmSupport.addDependencies(context, "implementation", dependencies.implementation().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
            AndroidSupport.linkLintDependencies(context,
                    dependencies.lintChecks().getOrElse(List.of()),
                    dependencies.lintPublish().getOrElse(List.of()));
        }

        String applicationId = data.applicationId().getOrNull();
        if (applicationId != null) {
            android.getDefaultConfig().setApplicationId(applicationId);
        }
        String versionName = data.versionName().getOrNull();
        if (versionName != null) {
            android.getDefaultConfig().setVersionName(versionName);
        }
        Integer versionCode = data.versionCode().getOrNull();
        if (versionCode != null) {
            android.getDefaultConfig().setVersionCode(versionCode);
        }
        Integer targetSdk = data.targetSdk().getOrNull();
        if (targetSdk != null) {
            android.getDefaultConfig().setTargetSdk(targetSdk);
        }

        ViewBinding viewBinding = data.viewBinding().getOrNull();
        if (viewBinding != null) {
            android.getBuildFeatures().setViewBinding(viewBinding.enabled().getOrElse(false));
        }
        DataBinding dataBinding = data.dataBinding().getOrNull();
        if (dataBinding != null) {
            android.getBuildFeatures().setDataBinding(dataBinding.enabled().getOrElse(false));
        }
    }
}
