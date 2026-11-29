package local.android;

import com.android.build.api.dsl.CommonExtension;
import com.android.build.api.dsl.UnitTestOptions;
import kotlin.Unit;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import local.common.BasicDependencies;
import local.common.DependencyDeclaration;
import local.common.JvmSupport;

import java.util.List;

/**
 * The helpers that configure the {@code android} extension of the Android Gradle Plugin (AGP) from the facades of the
 * {@code local.android} schema. The reactions of this module share them.
 */
final class AndroidSupport {

    static final int DEFAULT_MIN_ANDROID_SDK = 21;

    private AndroidSupport() {
    }

    /**
     * The {@code android} extension that a plugin of AGP adds to {@code project}.
     *
     * @throws org.gradle.api.UnknownDomainObjectException when no plugin of AGP is applied to {@code project}.
     */
    static CommonExtension androidExtension(Project project) {
        return (CommonExtension) project.getExtensions().getByName("android");
    }

    /**
     * Configures {@code android} from the properties of {@link AndroidSoftware}, except {@code targetSdk}. AGP has no
     * target API level for a library, and {@link AndroidApplicationReaction} configures it for an application.
     */
    static void linkAndroidSoftware(Project project, AndroidSoftware data, CommonExtension android) {
        String namespace = data.namespace().getOrNull();
        if (namespace != null) {
            android.setNamespace(namespace);
        }
        Integer compileSdk = data.compileSdk().getOrNull();
        if (compileSdk != null) {
            android.setCompileSdk(compileSdk);
        }
        android.getDefaultConfig().setMinSdk(data.minSdk().getOrElse(DEFAULT_MIN_ANDROID_SDK));
        android.getDefaultConfig().getVectorDrawables()
                .setUseSupportLibrary(data.vectorDrawablesUseSupportLibrary().getOrElse(false));

        // With built-in Kotlin, AGP compiles the Kotlin sources, and takes their JVM target from these compile options.
        int jdkVersion = data.jdkVersion().get();
        android.getCompileOptions().setSourceCompatibility(JavaVersion.toVersion(jdkVersion));
        android.getCompileOptions().setTargetCompatibility(JavaVersion.toVersion(jdkVersion));

        AndroidBuildTypes buildTypes = data.buildTypes().getOrNull();
        if (buildTypes != null) {
            AndroidBuildType debug = buildTypes.debug().getOrNull();
            if (debug != null) {
                linkBuildType(project, "debug", debug, android);
            }
            AndroidBuildType release = buildTypes.release().getOrNull();
            if (release != null) {
                linkBuildType(project, "release", release, android);
            }
        }

        AndroidTesting testing = data.testing().getOrNull();
        if (testing != null) {
            linkTesting(project, testing, android);
        }

        Lint lint = data.lint().getOrNull();
        if (lint != null) {
            android.getLint().setXmlReport(lint.xmlReport().getOrElse(false));
            android.getLint().setCheckDependencies(lint.checkDependencies().getOrElse(false));
        }

        configureDesugaring(project, data, android, jdkVersion);
    }

    static final String DEFAULT_DESUGAR_LIB_VERSION = "2.1.5";

    private static void configureDesugaring(Project project, AndroidSoftware data, CommonExtension android, int jdkVersion) {
        boolean enabled = data.coreLibraryDesugaring()
                .flatMap(Desugaring::enabled)
                .getOrElse(jdkVersion > 8);
        if (!enabled) {
            return;
        }
        android.getCompileOptions().setCoreLibraryDesugaringEnabled(true);
        String libVersion = data.coreLibraryDesugaring()
                .flatMap(Desugaring::libVersion)
                .getOrElse(DEFAULT_DESUGAR_LIB_VERSION);
        project.getDependencies().add("coreLibraryDesugaring", "com.android.tools:desugar_jdk_libs:" + libVersion);
    }

    private static void linkBuildType(Project project, String name, AndroidBuildType declared, CommonExtension android) {
        com.android.build.api.dsl.BuildType buildType =
                (com.android.build.api.dsl.BuildType) android.getBuildTypes().getByName(name);
        Minify minify = declared.minify().getOrNull();
        if (minify != null) {
            buildType.setMinifyEnabled(minify.enabled().getOrElse(false));
        }
        BasicDependencies dependencies = declared.dependencies().getOrNull();
        if (dependencies != null) {
            linkBuildTypeDependencies(project, name, dependencies);
        }
        for (String fileName : declared.defaultProguardFiles().getOrElse(List.of())) {
            buildType.proguardFile(android.getDefaultProguardFile(fileName));
        }
        for (String path : declared.proguardFiles().getOrElse(List.of())) {
            buildType.proguardFile(path);
        }
    }

    private static void linkBuildTypeDependencies(Project project, String name, BasicDependencies dependencies) {
        JvmSupport.addDependencies(project, name + "Implementation", dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, name + "CompileOnly", dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, name + "RuntimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
    }

    private static void linkTesting(Project project, AndroidTesting testing, CommonExtension android) {
        UnitTestOptions unitTests = android.getTestOptions().getUnitTests();
        TestOptions options = testing.testOptions().getOrNull();
        if (options != null) {
            unitTests.setIncludeAndroidResources(options.includeAndroidResources().getOrElse(false));
            unitTests.setReturnDefaultValues(options.returnDefaultValues().getOrElse(false));
        }

        boolean failOnNoDiscoveredTests = testing.failOnNoDiscoveredTests().getOrElse(true);
        unitTests.all(test -> {
            test.getFailOnNoDiscoveredTests().set(failOnNoDiscoveredTests);
            return Unit.INSTANCE;
        });

        AndroidTestingDependencies dependencies = testing.dependencies().getOrNull();
        if (dependencies != null) {
            JvmSupport.addDependencies(project, "testImplementation", dependencies.implementation().getOrElse(List.of()));
            JvmSupport.addDependencies(project, "testCompileOnly", dependencies.compileOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(project, "testRuntimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(project, "androidTestImplementation", dependencies.androidImplementation().getOrElse(List.of()));
        }
    }

    /**
     * Adds the lint dependencies of an Android project. It takes lists, since {@link AndroidDependencies} and
     * {@link AndroidLibraryDependencies} have no common type that declares the lint fields.
     */
    static void linkLintDependencies(Project project, List<DependencyDeclaration> lintChecks, List<DependencyDeclaration> lintPublish) {
        JvmSupport.addDependencies(project, "lintChecks", lintChecks);
        JvmSupport.addDependencies(project, "lintPublish", lintPublish);
    }
}
