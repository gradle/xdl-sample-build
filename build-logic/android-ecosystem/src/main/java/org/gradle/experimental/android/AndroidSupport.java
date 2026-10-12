package org.gradle.experimental.android;

import com.android.build.api.dsl.CommonExtension;
import com.android.build.api.dsl.UnitTestOptions;
import kotlin.Unit;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.experimental.common.BasicDependencies;
import org.gradle.experimental.common.DependencyDeclaration;
import org.gradle.experimental.common.JvmSupport;

import java.util.List;

/**
 * Shared linking logic for the android reactions, eager and facade-based. All
 * wiring runs in the restricted reaction context (no configureEach/afterEvaluate).
 */
final class AndroidSupport {

    static final int DEFAULT_MIN_ANDROID_SDK = 21;

    private AndroidSupport() {
    }

    /** The AGP extension is registered under a per-plugin public type; fetch by name. */
    static CommonExtension androidExtension(Project project) {
        return (CommonExtension) project.getExtensions().getByName("android");
    }

    /**
     * Wires the whole shared AndroidSoftware surface onto the AGP extension.
     * Under AGP 9 built-in Kotlin, compileOptions drives the Kotlin jvmTarget too.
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

    /** Convention: desugar automatically whenever a JDK newer than 8 is targeted. */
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

    /** Build-type wiring: minify, per-type dependencies, proguard files. */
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

    /** Unit-test wiring; per-task settings ride AGP's unitTests.all callback. */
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

    /** The lint configurations, shared by both dependency record flavors. */
    static void linkLintDependencies(Project project, List<DependencyDeclaration> lintChecks, List<DependencyDeclaration> lintPublish) {
        JvmSupport.addDependencies(project, "lintChecks", lintChecks);
        JvmSupport.addDependencies(project, "lintPublish", lintPublish);
    }
}
