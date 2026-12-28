package io.github.jakeayy.noserverblocks;

import java.lang.instrument.ClassFileTransformer;
import java.nio.charset.StandardCharsets;
import java.security.ProtectionDomain;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

final class BlocklistTransformer implements ClassFileTransformer {
    static final String CHECK_METHOD = "isBlockedServerHostName";
    static final String BLOCKLIST_URL = "https://sessionserver.mojang.com/blockedservers";

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> redefined,
                            ProtectionDomain domain, byte[] bytes) {
        if (loader == null || !mentionsBlocklist(bytes)) {
            return null;
        }
        try {
            return patch(className, bytes);
        } catch (Throwable t) {
            // The JVM silently swallows anything thrown from a transformer.
            log("Failed to patch " + className + ": " + t);
            return null;
        }
    }

    // Runs for every loaded class, so it avoids parsing the ones that can't match.
    private static boolean mentionsBlocklist(byte[] bytes) {
        String raw = new String(bytes, StandardCharsets.ISO_8859_1);
        return raw.contains(CHECK_METHOD) || raw.contains(BLOCKLIST_URL);
    }

    private static byte[] patch(String className, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(0);
        Patcher patcher = new Patcher(writer, className);
        reader.accept(patcher, 0);
        return patcher.changed ? writer.toByteArray() : null;
    }

    private static void log(String message) {
        System.out.println("[no-server-blocks] " + message);
    }

    private static final class Patcher extends ClassVisitor {
        private final String className;
        private boolean changed;

        Patcher(ClassVisitor next, String className) {
            super(Opcodes.ASM9, next);
            this.className = className;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
            boolean hasCode = (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0;

            if (hasCode && name.equals(CHECK_METHOD) && descriptor.endsWith(")Z")) {
                writeReturnFalse(method, access, descriptor);
                changed("Disabled blocklist check");
                return null;
            }
            return new UrlRemover(method);
        }

        private static void writeReturnFalse(MethodVisitor method, int access, String descriptor) {
            boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
            int argumentSize = Type.getArgumentsAndReturnSizes(descriptor) >> 2;
            method.visitCode();
            method.visitInsn(Opcodes.ICONST_0);
            method.visitInsn(Opcodes.IRETURN);
            method.visitMaxs(1, isStatic ? argumentSize - 1 : argumentSize);
            method.visitEnd();
        }

        private void changed(String what) {
            changed = true;
            log(what + " in " + className);
        }

        /**
         * Empties the blocklist URL. {@code new URL("")} then throws a MalformedURLException, which
         * every version already handles as a failed download, so no connection is opened.
         */
        private final class UrlRemover extends MethodVisitor {
            UrlRemover(MethodVisitor next) {
                super(Opcodes.ASM9, next);
            }

            @Override
            public void visitLdcInsn(Object value) {
                if (BLOCKLIST_URL.equals(value)) {
                    super.visitLdcInsn("");
                    changed("Disabled blocklist download");
                } else {
                    super.visitLdcInsn(value);
                }
            }
        }
    }
}
