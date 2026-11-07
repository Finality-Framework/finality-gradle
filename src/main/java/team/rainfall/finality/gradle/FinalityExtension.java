package team.rainfall.finality.gradle;

import org.gradle.api.Project;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

import javax.inject.Inject;

public abstract class FinalityExtension {
    public abstract Property<String> getName();
    public abstract Property<String> getId();
    public abstract Property<String> getVersion();
    public abstract Property<String> getDescription();
    public abstract Property<String> getMainClass();
    public abstract ListProperty<String> getDependencies();
    public abstract ListProperty<String> getConflicts();
    public abstract ListProperty<String> getMixins();
    public abstract Property<String> getStrategy();
    public abstract DirectoryProperty getOutputDirectory();

    @Inject
    public FinalityExtension(ObjectFactory objects, Project project) {
        getName().convention(project.getName());
        getId().convention(project.getName());
        getVersion().convention(project.provider(() -> String.valueOf(project.getVersion())));
        getDescription().convention("");
        getMainClass().convention("");
        getDependencies().convention(java.util.Collections.emptyList());
        getConflicts().convention(java.util.Collections.emptyList());
        getMixins().convention(java.util.Collections.emptyList());
        getStrategy().convention("eject");
        getOutputDirectory().convention(project.getLayout().getBuildDirectory().dir("plugins"));
    }
}
