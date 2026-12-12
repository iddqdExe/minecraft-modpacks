package mekanism.port.neoforgespi.language;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.ElementType;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mekanism.port.fml.loading.modscan.ModAnnotation;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Метаданные полей ContainerSync для исходного SyncMapper. Не загружаем каждый класс мода. */
public record ModFileScanData(List<AnnotationData> getAnnotations, List<IModFileInfo> getIModInfoData) {
    private static final String SYNC = "Lmekanism/common/inventory/container/sync/dynamic/ContainerSync;";

    public record AnnotationData(Type annotationType, ElementType targetType, Type clazz,
                                 String memberName, Map<String, Object> annotationData) {}

    public static ModFileScanData scan(ModContainer mod, String directory) {
        var result = new ArrayList<AnnotationData>();
        for (var root : mod.getRootPaths()) {
            var dir = root.resolve(directory);
            if (!Files.isDirectory(dir)) continue;
            try (var files = Files.walk(dir)) {
                for (var file : files.filter(p -> p.toString().endsWith(".class")).sorted().toList()) {
                    var reader = new ClassReader(Files.readAllBytes(file));
                    Type owner = Type.getObjectType(reader.getClassName());
                    reader.accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override public FieldVisitor visitField(int access, String field, String desc, String sig, Object initial) {
                            return new FieldVisitor(Opcodes.ASM9) {
                                @Override public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                                    if (!SYNC.equals(annotation)) return null;
                                    var values = new HashMap<String, Object>();
                                    result.add(new AnnotationData(Type.getType(annotation), ElementType.FIELD, owner, field, values));
                                    return new AnnotationVisitor(Opcodes.ASM9) {
                                        @Override public void visit(String name, Object value) { values.put(name, value); }
                                        @Override public void visitEnum(String name, String descriptor, String value) {
                                            values.put(name, new ModAnnotation.EnumHolder(descriptor, value));
                                        }
                                        @Override public AnnotationVisitor visitArray(String name) {
                                            List<Object> entries = new ArrayList<>();
                                            values.put(name, entries);
                                            return new AnnotationVisitor(Opcodes.ASM9) {
                                                @Override public void visit(String key, Object value) { entries.add(value); }
                                            };
                                        }
                                    };
                                }
                            };
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                }
            } catch (IOException e) {
                throw new UncheckedIOException("ContainerSync " + dir, e);
            }
        }
        return new ModFileScanData(List.copyOf(result), List.of(new IModFileInfo(mod.getMetadata().getId())));
    }
}
