package local.buildlogic;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.FileTree;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.process.CommandLineArgumentProvider;

import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gives the directories of the test repositories to the tests, in the system property {@code xdl.plugin.repo.dirs},
 * separated by the path separator. The content of the repositories is an input of the test task, which therefore
 * depends on the tasks that publish to them.
 */
public abstract class TestRepositoriesArguments implements CommandLineArgumentProvider {

    @Internal
    public abstract ConfigurableFileCollection getRepositories();

    /** The content of the repositories, without the {@code maven-metadata.xml} files, which hold the time of the publication. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public FileTree getRepositoriesContent() {
        return getRepositories().getAsFileTree().matching(files -> files.exclude("**/maven-metadata.xml*"));
    }

    @Override
    public Iterable<String> asArguments() {
        String directories = getRepositories().getFiles().stream()
            .map(File::getAbsolutePath)
            .collect(Collectors.joining(File.pathSeparator));
        return List.of("-Dxdl.plugin.repo.dirs=" + directories);
    }
}
