package net.seraphina.ninecun_lingtai.utility.jvm.trans;

import net.seraphina.ninecun_lingtai.utility.jvm.ann.Typer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.throwables.MixinError;
import org.spongepowered.asm.obfuscation.RemapperChain;
import org.spongepowered.asm.service.ServiceNotAvailableError;

import java.io.IOException;
import java.io.InputStream;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static org.objectweb.asm.Opcodes.*;

@SuppressWarnings("all")
public final class AccessGuardTransformer implements ClassFileTransformer {
    private static final String TO_CLASS_DESCRIPTOR =
            "Lnet/seraphina/ninecun_lingtai/utility/jvm/ann/ToClass;";
    private static final String METHOD_GUARD_OWNER =
            "net/seraphina/ninecun_lingtai/utility/jvm/asm/MethodAccessGuard";
    private static final String FIELD_GUARD_OWNER =
            "net/seraphina/ninecun_lingtai/utility/jvm/asm/FieldAccessGuard";

    private final Map<MethodKey, MethodRedirect> methodRedirects;
    private final Map<FieldKey, FieldRedirect> fieldRedirects;

    public AccessGuardTransformer() {
        RemapperChain remappers;
        try {
            MixinEnvironment environment = MixinEnvironment.getCurrentEnvironment();
            remappers = environment == null ? null : environment.getRemappers();
        } catch (RuntimeException | LinkageError | MixinError | ServiceNotAvailableError exception) {
            remappers = null;
        }
        Map<MethodKey, MethodRedirect> methods = new HashMap<>();
        Map<FieldKey, FieldRedirect> fields = new HashMap<>();
        ClassLoader loader = AccessGuardTransformer.class.getClassLoader();
        collectMethodRedirects(methods, remappers, readClassNode(loader, METHOD_GUARD_OWNER), loader);
        collectFieldRedirects(fields, remappers, readClassNode(loader, FIELD_GUARD_OWNER), loader);
        this.methodRedirects = Map.copyOf(methods);
        this.fieldRedirects = Map.copyOf(fields);
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined, ProtectionDomain protectionDomain, byte[] classfileBuffer) throws IllegalClassFormatException {
        if (className == null
                || classfileBuffer == null
                || METHOD_GUARD_OWNER.equals(className)
                || FIELD_GUARD_OWNER.equals(className)) {
            return null;
        }

        ClassNode classNode = new ClassNode();
        new ClassReader(classfileBuffer).accept(classNode, 0);

        boolean transformed = false;
        for (MethodNode method : classNode.methods) {
            for (AbstractInsnNode instruction = method.instructions.getFirst();
                 instruction != null; ) {
                AbstractInsnNode next = instruction.getNext();
                if (instruction instanceof MethodInsnNode call) {
                    MethodRedirect redirect = this.methodRedirects.get(new MethodKey(
                            call.owner,
                            call.name,
                            call.desc,
                            call.getOpcode() == INVOKESTATIC
                    ));
                    if (redirect != null) {
                        call.setOpcode(INVOKESTATIC);
                        call.owner = redirect.owner;
                        call.name = redirect.name;
                        call.desc = redirect.descriptor;
                        call.itf = false;
                        transformed = true;
                    }
                } else if (instruction instanceof InvokeDynamicInsnNode dynamic) {
                    Handle bootstrap = mapHandle(dynamic.bsm);
                    if (bootstrap != dynamic.bsm) {
                        dynamic.bsm = bootstrap;
                        transformed = true;
                    }
                    for (int index = 0; index < dynamic.bsmArgs.length; index++) {
                        Object mapped = mapConstant(dynamic.bsmArgs[index]);
                        if (mapped != dynamic.bsmArgs[index]) {
                            dynamic.bsmArgs[index] = mapped;
                            transformed = true;
                        }
                    }
                } else if (instruction instanceof LdcInsnNode constant) {
                    Object mapped = mapConstant(constant.cst);
                    if (mapped != constant.cst) {
                        constant.cst = mapped;
                        transformed = true;
                    }
                } else if (instruction instanceof FieldInsnNode field
                        && replaceField(method, field)) {
                    transformed = true;
                }
                instruction = next;
            }
        }

        if (!transformed) {
            return null;
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }

    private static void collectMethodRedirects(
            Map<MethodKey, MethodRedirect> redirects,
            RemapperChain remappers,
            ClassNode guardClass,
            ClassLoader loader
    ) {
        if (guardClass == null) {
            return;
        }
        for (MethodNode guardMethod : guardClass.methods) {
            AnnotationNode annotation = guardAnnotation(guardMethod);
            if (annotation == null
                    || !isTyper(annotation, Typer.Method)
                    || (guardMethod.access & ACC_STATIC) == 0) {
                continue;
            }

            for (String owner : annotationOwners(annotation)) {
                ClassNode targetClass = readClassNode(loader, owner);
                if (targetClass == null) {
                    continue;
                }
                for (String targetName : targetNames(annotation, guardMethod.name)) {
                    for (MethodNode targetMethod : targetClass.methods) {
                        String mappedName = mapName(
                                remappers,
                                true,
                                owner,
                                targetName,
                                targetMethod.desc
                        );
                        if (!mappedName.equals(targetMethod.name)
                                && !targetName.equals(targetMethod.name)) {
                            continue;
                        }

                        boolean targetStatic = (targetMethod.access & ACC_STATIC) != 0;
                        String expectedGuardDescriptor = targetMethod.desc;
                        if (!targetStatic) {
                            Type methodType = Type.getMethodType(targetMethod.desc);
                            Type[] arguments = methodType.getArgumentTypes();
                            Type[] guardedArguments = new Type[arguments.length + 1];
                            guardedArguments[0] = Type.getObjectType(owner);
                            System.arraycopy(arguments, 0, guardedArguments, 1, arguments.length);
                            expectedGuardDescriptor = Type.getMethodDescriptor(
                                    methodType.getReturnType(),
                                    guardedArguments
                            );
                        }
                        if (!expectedGuardDescriptor.equals(guardMethod.desc)) {
                            continue;
                        }

                        redirects.put(
                                new MethodKey(
                                        owner,
                                        targetMethod.name,
                                        targetMethod.desc,
                                        targetStatic
                                ),
                                new MethodRedirect(
                                        METHOD_GUARD_OWNER,
                                        guardMethod.name,
                                        guardMethod.desc
                                )
                        );
                    }
                }
            }
        }
    }

    private static void collectFieldRedirects(
            Map<FieldKey, FieldRedirect> redirects,
            RemapperChain remappers,
            ClassNode guardClass,
            ClassLoader loader
    ) {
        if (guardClass == null) {
            return;
        }
        for (MethodNode guardMethod : guardClass.methods) {
            AnnotationNode annotation = guardAnnotation(guardMethod);
            if (annotation == null
                    || !isTyper(annotation, Typer.Field)
                    || (guardMethod.access & ACC_STATIC) == 0) {
                continue;
            }

            Type[] guardArguments = Type.getArgumentTypes(guardMethod.desc);
            boolean setter = Type.getReturnType(guardMethod.desc).getSort() == Type.VOID;
            for (String owner : annotationOwners(annotation)) {
                ClassNode targetClass = readClassNode(loader, owner);
                if (targetClass == null) {
                    continue;
                }
                String guardName = guardMethod.name;
                String prefix = guardName.startsWith("get") || guardName.startsWith("set")
                        ? guardName.substring(0, 3)
                        : guardName.startsWith("is") ? guardName.substring(0, 2) : "";
                String defaultFieldName = prefix.isEmpty()
                        || guardName.length() == prefix.length()
                        ? guardName
                        : Character.toLowerCase(guardName.charAt(prefix.length()))
                        + guardName.substring(prefix.length() + 1);
                for (String targetName : targetNames(annotation, defaultFieldName)) {
                    for (FieldNode targetField : targetClass.fields) {
                        String mappedName = mapName(
                                remappers,
                                false,
                                owner,
                                targetName,
                                targetField.desc
                        );
                        if (!mappedName.equals(targetField.name)
                                && !targetName.equals(targetField.name)) {
                            continue;
                        }

                        boolean targetStatic = (targetField.access & ACC_STATIC) != 0;
                        boolean receiverArgument = false;
                        boolean valueArgument = false;
                        if (setter) {
                            if (targetStatic) {
                                if (guardArguments.length > 1) {
                                    continue;
                                }
                                valueArgument = guardArguments.length == 1;
                            } else if (guardArguments.length == 1) {
                                valueArgument = true;
                            } else if (guardArguments.length == 2) {
                                receiverArgument = true;
                                valueArgument = true;
                            } else if (guardArguments.length != 0) {
                                continue;
                            }
                        } else {
                            if (targetStatic) {
                                if (guardArguments.length != 0) {
                                    continue;
                                }
                            } else {
                                if (guardArguments.length > 1) {
                                    continue;
                                }
                                receiverArgument = guardArguments.length == 1;
                            }
                        }

                        int opcode = targetStatic
                                ? (setter ? PUTSTATIC : GETSTATIC)
                                : (setter ? PUTFIELD : GETFIELD);
                        redirects.put(
                                new FieldKey(
                                        owner,
                                        targetField.name,
                                        targetField.desc,
                                        opcode
                                ),
                                new FieldRedirect(
                                        FIELD_GUARD_OWNER,
                                        guardMethod.name,
                                        guardMethod.desc,
                                        receiverArgument,
                                        valueArgument
                                )
                        );
                    }
                }
            }
        }
    }

    private static ClassNode readClassNode(ClassLoader loader, String internalName) {
        String resourceName = internalName + ".class";
        try (InputStream stream = loader == null
                ? ClassLoader.getSystemResourceAsStream(resourceName)
                : loader.getResourceAsStream(resourceName)) {
            if (stream == null) {
                return null;
            }
            ClassNode classNode = new ClassNode();
            new ClassReader(stream).accept(
                    classNode,
                    ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES
            );
            return classNode;
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    private static AnnotationNode guardAnnotation(MethodNode method) {
        if (method.visibleAnnotations != null) {
            for (AnnotationNode annotation : method.visibleAnnotations) {
                if (TO_CLASS_DESCRIPTOR.equals(annotation.desc)) {
                    return annotation;
                }
            }
        }
        if (method.invisibleAnnotations != null) {
            for (AnnotationNode annotation : method.invisibleAnnotations) {
                if (TO_CLASS_DESCRIPTOR.equals(annotation.desc)) {
                    return annotation;
                }
            }
        }
        return null;
    }

    private static boolean isTyper(AnnotationNode annotation, Typer typer) {
        Object value = annotationValue(annotation, "ty");
        return value instanceof String[] enumValue
                && enumValue.length == 2
                && typer.name().equals(enumValue[1]);
    }

    private static Set<String> annotationOwners(AnnotationNode annotation) {
        Object value = annotationValue(annotation, "value");
        Set<String> owners = new LinkedHashSet<>();
        if (value instanceof Iterable<?> values) {
            for (Object item : values) {
                if (item instanceof Type targetType
                        && targetType.getSort() == Type.OBJECT) {
                    owners.add(targetType.getInternalName());
                }
            }
            return owners;
        }
        Type[] targetTypes = value instanceof Type[] types
                ? types
                : value instanceof Type type ? new Type[]{type} : new Type[0];
        for (Type targetType : targetTypes) {
            if (targetType.getSort() == Type.OBJECT) {
                owners.add(targetType.getInternalName());
            }
        }
        return owners;
    }

    private static Object annotationValue(AnnotationNode annotation, String name) {
        if (annotation.values == null) {
            return null;
        }
        for (int index = 0; index + 1 < annotation.values.size(); index += 2) {
            if (name.equals(annotation.values.get(index))) {
                return annotation.values.get(index + 1);
            }
        }
        return null;
    }

    private boolean replaceField(MethodNode method, FieldInsnNode field) {
        FieldRedirect redirect = this.fieldRedirects.get(new FieldKey(
                field.owner,
                field.name,
                field.desc,
                field.getOpcode()
        ));
        if (redirect == null) {
            return false;
        }

        InsnList replacement = new InsnList();
        if (field.getOpcode() == GETFIELD && !redirect.receiverArgument) {
            replacement.add(new InsnNode(POP));
        } else if (field.getOpcode() == PUTFIELD && !redirect.receiverArgument) {
            Type valueType = Type.getType(field.desc);
            int valueLocal = method.maxLocals;
            method.maxLocals += valueType.getSize();
            int storeOpcode = switch (valueType.getSort()) {
                case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> ISTORE;
                case Type.FLOAT -> FSTORE;
                case Type.LONG -> LSTORE;
                case Type.DOUBLE -> DSTORE;
                default -> ASTORE;
            };
            replacement.add(new VarInsnNode(storeOpcode, valueLocal));
            replacement.add(new InsnNode(POP));
            if (redirect.valueArgument) {
                int loadOpcode = switch (valueType.getSort()) {
                    case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> ILOAD;
                    case Type.FLOAT -> FLOAD;
                    case Type.LONG -> LLOAD;
                    case Type.DOUBLE -> DLOAD;
                    default -> ALOAD;
                };
                replacement.add(new VarInsnNode(loadOpcode, valueLocal));
            }
        } else if (field.getOpcode() == PUTSTATIC && !redirect.valueArgument) {
            replacement.add(new InsnNode(Type.getType(field.desc).getSize() == 2 ? POP2 : POP));
        }

        replacement.add(new MethodInsnNode(
                INVOKESTATIC,
                redirect.owner,
                redirect.name,
                redirect.descriptor,
                false
        ));
        method.instructions.insertBefore(field, replacement);
        method.instructions.remove(field);
        return true;
    }

    private Object mapConstant(Object constant) {
        if (constant instanceof Handle handle) {
            return mapHandle(handle);
        }
        if (constant instanceof ConstantDynamic dynamic) {
            Handle bootstrap = mapHandle(dynamic.getBootstrapMethod());
            Object[] arguments = new Object[dynamic.getBootstrapMethodArgumentCount()];
            boolean changed = bootstrap != dynamic.getBootstrapMethod();
            for (int index = 0; index < arguments.length; index++) {
                Object original = dynamic.getBootstrapMethodArgument(index);
                Object mapped = mapConstant(original);
                arguments[index] = mapped;
                changed |= mapped != original;
            }
            if (changed) {
                return new ConstantDynamic(
                        dynamic.getName(),
                        dynamic.getDescriptor(),
                        bootstrap,
                        arguments
                );
            }
        }
        return constant;
    }

    private Handle mapHandle(Handle handle) {
        if (handle.getTag() != H_INVOKESTATIC
                && handle.getTag() != H_INVOKEVIRTUAL
                && handle.getTag() != H_INVOKESPECIAL
                && handle.getTag() != H_INVOKEINTERFACE) {
            return handle;
        }
        MethodRedirect redirect = this.methodRedirects.get(new MethodKey(
                handle.getOwner(),
                handle.getName(),
                handle.getDesc(),
                handle.getTag() == H_INVOKESTATIC
        ));
        if (redirect == null) {
            return handle;
        }
        return new Handle(
                H_INVOKESTATIC,
                redirect.owner,
                redirect.name,
                redirect.descriptor,
                false
        );
    }

    private static String mapName(
            RemapperChain remappers,
            boolean method,
            String owner,
            String name,
            String descriptor
    ) {
        if (remappers == null) {
            return name;
        }
        try {
            return method
                    ? remappers.mapMethodName(owner, name, descriptor)
                    : remappers.mapFieldName(owner, name, descriptor);
        } catch (RuntimeException | LinkageError | MixinError exception) {
            return name;
        }
    }

    private static Set<String> targetNames(AnnotationNode annotation, String defaultName) {
        Object value = annotationValue(annotation, "target");
        Set<String> names = new LinkedHashSet<>();
        if (value instanceof Iterable<?> values) {
            for (Object item : values) {
                if (item instanceof String target && !target.isBlank()) {
                    names.add(target);
                }
            }
            if (names.isEmpty()) {
                names.add(defaultName);
            }
            return names;
        }
        String[] targets = value instanceof String[] strings
                ? strings
                : value instanceof String string ? new String[]{string} : new String[0];
        for (String target : targets) {
            if (!target.isBlank()) {
                names.add(target);
            }
        }
        if (names.isEmpty()) {
            names.add(defaultName);
        }
        return names;
    }

    private record MethodKey(
            String owner,
            String name,
            String descriptor,
            boolean staticInvocation
    ) {
    }

    private record MethodRedirect(String owner, String name, String descriptor) {
    }

    private record FieldKey(String owner, String name, String descriptor, int opcode) {
    }

    private record FieldRedirect(
            String owner,
            String name,
            String descriptor,
            boolean receiverArgument,
            boolean valueArgument
    ) {
    }
}
