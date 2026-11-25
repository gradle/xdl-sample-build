package local.jvm;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;

/**
 * Reacts to the {@code javaApplication} root: applies the official application
 * plugin. The default test suite unconditionally uses JUnit Jupiter.
 */
public class JavaApplicationReaction implements Reaction<JavaApplication, Project> {

    @Override
    public void on(JavaApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
