package team.rainfall.finality.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.Jar;

public final class FinalityGradlePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        FinalityExtension extension = project.getExtensions().create("finality", FinalityExtension.class);
        TaskProvider<Jar> jar = project.getTasks().named("jar", Jar.class);
        TaskProvider<Jar> pluginJar;
        TaskProvider<Jar> fatJar = null;
        if (project.getTasks().findByName("shadowJar") instanceof Jar) {
            pluginJar = project.getTasks().named("shadowJar", Jar.class);
        } else {
            fatJar = project.getTasks().register("finalityFatJar", Jar.class, task -> {
                task.getArchiveClassifier().set("all");
                task.from(jar.flatMap(Jar::getArchiveFile).map(archive -> project.zipTree(archive.getAsFile())));
                task.dependsOn(jar);
                for (java.io.File dependency : project.getConfigurations().getByName("runtimeClasspath").getFiles()) {
                    if (dependency.isDirectory()) task.from(dependency);
                    else if (dependency.getName().endsWith(".jar")) task.from(project.zipTree(dependency));
                }
                task.setDuplicatesStrategy(org.gradle.api.file.DuplicatesStrategy.EXCLUDE);
            });
            pluginJar = fatJar;
        }
        TaskProvider<PackagePluginJar> packagePlugin = project.getTasks().register("packagePlugin", PackagePluginJar.class, task -> {
            task.setGroup("build");
            task.setDescription("Packages the project as a standard Finality plugin JAR.");
            task.dependsOn(pluginJar);
            task.getClassesJar().set(pluginJar.flatMap(Jar::getArchiveFile));
            task.getPluginName().set(extension.getName());
            task.getPluginId().set(extension.getId());
            task.getPluginVersion().set(extension.getVersion());
            task.getPluginDescription().set(extension.getDescription());
            task.getPluginMainClass().set(extension.getMainClass());
            task.getDependencies().set(extension.getDependencies());
            task.getConflicts().set(extension.getConflicts());
            task.getMixins().set(extension.getMixins());
            task.getStrategy().set(extension.getStrategy());
            java.io.File manualPatch = project.file("src/main/resources/patch.json");
            if (manualPatch.isFile()) task.getManualPatchJson().set(manualPatch);
            task.getArchiveFile().set(project.getLayout().file(extension.getOutputDirectory().map(directory ->
                    new java.io.File(directory.getAsFile(), extension.getId().get() + "-" + extension.getVersion().get() + ".jar"))));
        });
        project.getTasks().named("assemble").configure(task -> task.dependsOn(packagePlugin));
    }
}
