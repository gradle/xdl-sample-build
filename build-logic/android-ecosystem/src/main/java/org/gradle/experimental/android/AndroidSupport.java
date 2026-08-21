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

        data.buildTypes().ifPresent(buildTypes -> {
            buildTypes.debug().ifPresent(declared -> linkBuildType(project, "debug", declared, android));
            buildTypes.release().ifPresent(declared -> linkBuildType(project, "release", declared, android));
        });

        data.testing().ifPresent(testing -> linkTesting(project, testing, android));

        data.lint().ifPresent(lint -> {
            android.getLint().setXmlReport(lint.xmlReport().getOrElse(false));
            android.getLint().setCheckDependencies(lint.checkDependencies().getOrElse(false));
        });

        configureDesugaring(project, data, android, jdkVersion);
        configureKotlinSerialization(project, data);
        configureCompose(project, data, android);
        configureHilt(project, data);
        configureRoom(project, data);
    }

    static final String DEFAULT_DESUGAR_LIB_VERSION = "2.1.5";
    static final String DEFAULT_SERIALIZATION_VERSION = "1.9.0";
    // Newest BOM whose compose line (1.11.x) compiles against SDK 36; the
    // 2026.08.00 BOM (compose 1.12) demands compileSdk 37.
    static final String COMPOSE_BOM = "androidx.compose:compose-bom:2026.06.01";

    /** Convention: desugar automatically whenever a JDK newer than 8 is targeted. */
    private static void configureDesugaring(Project project, AndroidSoftware data, CommonExtension android, int jdkVersion) {
        boolean enabled = data.coreLibraryDesugaring()
                .map(desugaring -> desugaring.enabled().getOrElse(jdkVersion > 8))
                .orElse(jdkVersion > 8);
        if (!enabled) {
            return;
        }
        android.getCompileOptions().setCoreLibraryDesugaringEnabled(true);
        String libVersion = data.coreLibraryDesugaring()
                .map(desugaring -> desugaring.libVersion().getOrElse(DEFAULT_DESUGAR_LIB_VERSION))
                .orElse(DEFAULT_DESUGAR_LIB_VERSION);
        project.getDependencies().add("coreLibraryDesugaring", "com.android.tools:desugar_jdk_libs:" + libVersion);
    }

    /** Applies the serialization compiler plugin (works under built-in Kotlin). */
    private static void configureKotlinSerialization(Project project, AndroidSoftware data) {
        data.kotlinSerialization().ifPresent(serialization -> {
            if (!serialization.enabled().getOrElse(false)) {
                return;
            }
            project.getPluginManager().apply("org.jetbrains.kotlin.plugin.serialization");
            if (serialization.jsonEnabled().getOrElse(false)) {
                project.getDependencies().add("implementation",
                        "org.jetbrains.kotlinx:kotlinx-serialization-json:"
                                + serialization.version().getOrElse(DEFAULT_SERIALIZATION_VERSION));
            }
        });
    }

    /** Compose wiring: compiler plugin, BOM, tooling deps, Robolectric resources. */
    private static void configureCompose(Project project, AndroidSoftware data, CommonExtension android) {
        data.compose().ifPresent(compose -> {
            if (!compose.enabled().getOrElse(false)) {
                return;
            }
            project.getPluginManager().apply("org.jetbrains.kotlin.plugin.compose");
            android.getBuildFeatures().setCompose(true);

            var dependencies = project.getDependencies();
            dependencies.add("implementation", dependencies.platform(COMPOSE_BOM));
            dependencies.add("testImplementation", dependencies.platform(COMPOSE_BOM));
            dependencies.add("androidTestImplementation", dependencies.platform(COMPOSE_BOM));
            dependencies.add("implementation", "androidx.compose.ui:ui-tooling-preview");
            dependencies.add("debugImplementation", "androidx.compose.ui:ui-tooling");

            android.getTestOptions().getUnitTests().setIncludeAndroidResources(true);
        });
    }

    /** Build-type wiring: minify, per-type dependencies, proguard files. */
    private static void linkBuildType(Project project, String name, AndroidBuildType declared, CommonExtension android) {
        com.android.build.api.dsl.BuildType buildType =
                (com.android.build.api.dsl.BuildType) android.getBuildTypes().getByName(name);
        declared.minify().ifPresent(minify ->
                buildType.setMinifyEnabled(minify.enabled().getOrElse(false)));
        declared.dependencies().ifPresent(dependencies -> linkBuildTypeDependencies(project, name, dependencies));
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
        testing.testOptions().ifPresent(options -> {
            unitTests.setIncludeAndroidResources(options.includeAndroidResources().getOrElse(false));
            unitTests.setReturnDefaultValues(options.returnDefaultValues().getOrElse(false));
        });

        boolean failOnNoDiscoveredTests = testing.failOnNoDiscoveredTests().getOrElse(true);
        unitTests.all(test -> {
            test.getFailOnNoDiscoveredTests().set(failOnNoDiscoveredTests);
            return Unit.INSTANCE;
        });

        testing.dependencies().ifPresent(dependencies -> {
            JvmSupport.addDependencies(project, "testImplementation", dependencies.implementation().getOrElse(List.of()));
            JvmSupport.addDependencies(project, "testCompileOnly", dependencies.compileOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(project, "testRuntimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(project, "androidTestImplementation", dependencies.androidImplementation().getOrElse(List.of()));
        });
    }

    static final String HILT_VERSION = "2.60.1";
    static final String DEFAULT_ROOM_VERSION = "2.8.4";

    /** Hilt wiring: KSP + the hilt plugin + the runtime/compiler dependencies. */
    private static void configureHilt(Project project, AndroidSoftware data) {
        data.hilt().ifPresent(hilt -> {
            if (!hilt.enabled().getOrElse(false)) {
                return;
            }
            project.getPluginManager().apply("com.google.devtools.ksp");
            project.getDependencies().add("ksp", "com.google.dagger:hilt-android-compiler:" + HILT_VERSION);
            project.getPluginManager().apply("dagger.hilt.android.plugin");
            project.getDependencies().add("implementation", "com.google.dagger:hilt-android:" + HILT_VERSION);
            project.getDependencies().add("kspTest", "com.google.dagger:hilt-android-compiler:" + HILT_VERSION);
        });
    }

    /** Room wiring: room + KSP plugins, kotlin codegen, schema directory, deps. */
    private static void configureRoom(Project project, AndroidSoftware data) {
        data.room().ifPresent(room -> {
            if (!room.enabled().getOrElse(false)) {
                return;
            }
            project.getPluginManager().apply("androidx.room");
            project.getPluginManager().apply("com.google.devtools.ksp");

            project.getExtensions().getByType(com.google.devtools.ksp.gradle.KspExtension.class)
                    .arg("room.generateKotlin", "true");

            androidx.room.gradle.RoomExtension roomExtension =
                    project.getExtensions().getByType(androidx.room.gradle.RoomExtension.class);
            String schemaDirectory = room.schemaDirectory().getOrNull();
            if (schemaDirectory != null) {
                roomExtension.schemaDirectory(schemaDirectory);
            }

            String version = room.version().getOrElse(DEFAULT_ROOM_VERSION);
            project.getDependencies().add("implementation", "androidx.room:room-runtime:" + version);
            project.getDependencies().add("implementation", "androidx.room:room-ktx:" + version);
            project.getDependencies().add("ksp", "androidx.room:room-compiler:" + version);
        });
    }

    /** The lint configurations, shared by both dependency record flavors. */
    static void linkLintDependencies(Project project, List<DependencyDeclaration> lintChecks, List<DependencyDeclaration> lintPublish) {
        JvmSupport.addDependencies(project, "lintChecks", lintChecks);
        JvmSupport.addDependencies(project, "lintPublish", lintPublish);
    }
}
