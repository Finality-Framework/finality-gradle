package team.rainfall.finality.gradle;

import groovy.json.JsonOutput;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import javax.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

public abstract class PackagePluginJar extends DefaultTask {
    private static final String MIXIN_ANNOTATION = "Lteam/rainfall/lumipatch/Mixin;";

    @InputFile @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getClassesJar();
    @Input public abstract Property<String> getPluginName();
    @Input public abstract Property<String> getPluginId();
    @Input public abstract Property<String> getPluginVersion();
    @Input public abstract Property<String> getPluginDescription();
    @Input public abstract Property<String> getPluginMainClass();
    @Input public abstract ListProperty<String> getDependencies();
    @Input public abstract ListProperty<String> getConflicts();
    @Input public abstract ListProperty<String> getMixins();
    @Input public abstract Property<String> getStrategy();
    @Optional @InputFile @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getManualPatchJson();
    @OutputFile public abstract RegularFileProperty getArchiveFile();

    @Inject public PackagePluginJar() { getArchiveFile().finalizeValueOnRead(); }

    @TaskAction
    public void packagePlugin() throws IOException {
        Path source = getClassesJar().get().getAsFile().toPath();
        Path output = getArchiveFile().get().getAsFile().toPath();
        Files.createDirectories(output.getParent());
        Path temporary = output.resolveSibling(output.getFileName() + ".tmp");
        try {
            try (JarFile input = new JarFile(source.toFile());
                 OutputStream stream = Files.newOutputStream(temporary);
                 JarOutputStream jar = new JarOutputStream(stream)) {
                java.util.Enumeration<JarEntry> entries = input.entries();
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    if (entry.getName().equals("manifest.json") || entry.getName().equals("patch.json")) continue;
                    jar.putNextEntry(new JarEntry(entry.getName()));
                    if (!entry.isDirectory()) try (InputStream bytes = input.getInputStream(entry)) { copy(bytes, jar); }
                    jar.closeEntry();
                }
                writeJson(jar, "manifest.json", manifest());
                if (getManualPatchJson().isPresent()) {
                    jar.putNextEntry(new JarEntry("patch.json"));
                    try (InputStream patch = Files.newInputStream(getManualPatchJson().get().getAsFile().toPath())) { copy(patch, jar); }
                    jar.closeEntry();
                } else writeJson(jar, "patch.json", patch(source));
            }
            Files.move(temporary, output, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporary); }
        getLogger().lifecycle("Created Finality plugin: {}", output);
    }

    private Map<String, Object> manifest() {
        Map<String, Object> value = new LinkedHashMap<String, Object>();
        value.put("name", getPluginName().get()); value.put("id", getPluginId().get());
        value.put("version", getPluginVersion().get()); value.put("description", getPluginDescription().get());
        if (!getPluginMainClass().get().trim().isEmpty()) value.put("main-class", getPluginMainClass().get());
        value.put("dependencies", getDependencies().get()); value.put("conflicts", getConflicts().get());
        value.put("strategy", getStrategy().get()); return value;
    }
    private Map<String, Object> patch(Path source) throws IOException {
        LinkedHashSet<String> mixins = new LinkedHashSet<String>(getMixins().get());
        mixins.addAll(findAnnotatedMixins(source));
        Map<String, Object> value = new LinkedHashMap<String, Object>();
        value.put("mixins", new ArrayList<String>(mixins));
        return value;
    }

    private List<String> findAnnotatedMixins(Path source) throws IOException {
        LinkedHashSet<String> mixins = new LinkedHashSet<String>();
        try (JarFile input = new JarFile(source.toFile())) {
            Enumeration<JarEntry> entries = input.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().endsWith(".class")) continue;
                try (InputStream bytes = input.getInputStream(entry)) {
                    if (ClassFileMixinScanner.hasMixinAnnotation(bytes)) {
                        String className = entry.getName().substring(0, entry.getName().length() - 6).replace('/', '.');
                        if (className.startsWith("META-INF.versions.")) {
                            className = className.substring(className.indexOf('.', "META-INF.versions.".length()) + 1);
                        }
                        mixins.add(className);
                    }
                }
            }
        }
        return new ArrayList<String>(mixins);
    }

    private static final class ClassFileMixinScanner {
        private ClassFileMixinScanner() { }

        static boolean hasMixinAnnotation(InputStream input) throws IOException {
            final boolean[] found = {false};
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public org.objectweb.asm.AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (MIXIN_ANNOTATION.equals(descriptor)) found[0] = true;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return found[0];
        }
    }
    private void writeJson(JarOutputStream jar, String name, Map<String, Object> value) throws IOException {
        jar.putNextEntry(new JarEntry(name)); jar.write(JsonOutput.toJson(value).getBytes(java.nio.charset.StandardCharsets.UTF_8)); jar.closeEntry();
    }
    private void copy(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192]; int count; while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
    }
}
