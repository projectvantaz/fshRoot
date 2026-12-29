import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.DexFile;
import org.jf.dexlib2.iface.ExceptionHandler;
import org.jf.dexlib2.iface.Field;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.TryBlock;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.instruction.formats.Instruction21c;
import org.jf.dexlib2.iface.instruction.formats.Instruction31c;
import org.jf.dexlib2.iface.instruction.formats.Instruction35c;
import org.jf.dexlib2.iface.reference.FieldReference;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.Reference;
import org.jf.dexlib2.iface.reference.StringReference;
import org.jf.dexlib2.iface.reference.TypeReference;
import org.jf.dexlib2.immutable.ImmutableClassDef;
import org.jf.dexlib2.immutable.ImmutableMethod;
import org.jf.dexlib2.immutable.ImmutableMethodImplementation;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction21c;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction31c;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction35c;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;
import org.jf.dexlib2.immutable.reference.ImmutableStringReference;

/**
 * Replace lol.stripes.groot.Rooter in the compiled classes.dex with the reference
 * DEX implementation, rebranding user-facing strings. Usage:
 *   java -cp <dexlib2 deps> PatchRooter <ours.dex> <rooter-ref.dex> <wadb.dex> <out.dex>
 */
public class PatchRooter {
    private static final String ROOTER = "Llol/stripes/groot/Rooter;";

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("usage: PatchRooter ours.dex rooter-ref.dex wadb.dex out.dex");
        }
        DexBackedDexFile ours = DexFileFactory.loadDexFile(new File(args[0]), null);
        DexBackedDexFile ref = DexFileFactory.loadDexFile(new File(args[1]), null);
        DexBackedDexFile wadb = DexFileFactory.loadDexFile(new File(args[2]), null);
        Opcodes opcodes = ours.getOpcodes();

        ClassDef srcClass = find(ref, ROOTER);
        if (srcClass == null || find(ours, ROOTER) == null) {
            throw new IllegalStateException("Rooter class missing");
        }

        Set<String> ourTypes = new HashSet<>();
        Set<String> ourMethods = new HashSet<>();
        Set<String> ourFields = new HashSet<>();
        for (DexBackedDexFile dex : new DexBackedDexFile[]{ours, wadb}) {
            for (ClassDef cd : dex.getClasses()) {
                ourTypes.add(cd.getType());
                for (Field f : cd.getFields()) {
                    ourFields.add(key(cd.getType(), f.getName(), f.getType()));
                }
                for (Method m : cd.getMethods()) {
                    ourMethods.add(mkey(cd.getType(), m.getName(), m.getReturnType(), join(m.getParameterTypes())));
                }
            }
        }

        int rebranded = 0;
        int missing = 0;
        List<Method> methods = new ArrayList<>();
        for (Method m : srcClass.getMethods()) {
            MethodImplementation impl = m.getImplementation();
            MethodImplementation patchedImpl = null;
            if (impl != null) {
                List<Instruction> rewritten = new ArrayList<>();
                for (Instruction ins : impl.getInstructions()) {
                    if (ins.getOpcode() == Opcode.CONST_STRING) {
                        String str = null;
                        int reg = 0;
                        boolean jumbo = false;
                        if (ins instanceof Instruction21c) {
                            Instruction21c c = (Instruction21c) ins;
                            str = ((StringReference) c.getReference()).getString();
                            reg = c.getRegisterA();
                        } else if (ins instanceof Instruction31c) {
                            Instruction31c c = (Instruction31c) ins;
                            str = ((StringReference) c.getReference()).getString();
                            reg = c.getRegisterA();
                            jumbo = true;
                        }
                        if (str != null && str.contains("Groot")) {
                            String t = str.replace("Groot", "fsh");
                            rewritten.add(jumbo
                                    ? new ImmutableInstruction31c(Opcode.CONST_STRING, reg, new ImmutableStringReference(t))
                                    : new ImmutableInstruction21c(Opcode.CONST_STRING, reg, new ImmutableStringReference(t)));
                            rebranded++;
                            continue;
                        }
                    }
                    // R8/D8 in the reference DEX uses -IA synthetic inner constructors;
                    // javac emits (I)V for the same private inner classes.
                    if (ins.getOpcode() == Opcode.INVOKE_DIRECT && ins instanceof Instruction35c) {
                        Instruction35c c = (Instruction35c) ins;
                        MethodReference mr = (MethodReference) c.getReference();
                        String owner = mr.getDefiningClass();
                        if (mr.getName().equals("<init>")
                                && (owner.equals("Llol/stripes/groot/Rooter$AlreadyRoot;")
                                    || owner.equals("Llol/stripes/groot/Rooter$Warn;"))) {
                            rewritten.add(new ImmutableInstruction35c(Opcode.INVOKE_DIRECT, c.getRegisterCount(),
                                    c.getRegisterC(), c.getRegisterD(), c.getRegisterE(), c.getRegisterF(),
                                    c.getRegisterG(), new ImmutableMethodReference(owner, "<init>",
                                            Collections.singletonList("I"), "V")));
                            continue;
                        }
                    }
                    rewritten.add(ins);
                }
                for (Instruction ins : rewritten) {
                    if (!(ins instanceof ReferenceInstruction)) continue;
                    Reference insRef = ((ReferenceInstruction) ins).getReference();
                    if (insRef instanceof MethodReference && isOwn(((MethodReference) insRef).getDefiningClass())) {
                        MethodReference mr = (MethodReference) insRef;
                        String k = mkey(mr.getDefiningClass(), mr.getName(), mr.getReturnType(),
                                join(mr.getParameterTypes()));
                        if (!ourMethods.contains(k)) {
                            System.out.println("MISSING METHOD: " + k);
                            missing++;
                        }
                    } else if (insRef instanceof FieldReference && isOwn(((FieldReference) insRef).getDefiningClass())) {
                        FieldReference fr = (FieldReference) insRef;
                        if (!ourFields.contains(key(fr.getDefiningClass(), fr.getName(), fr.getType()))) {
                            System.out.println("MISSING FIELD: " + fr);
                            missing++;
                        }
                    } else if (insRef instanceof TypeReference && isOwn(((TypeReference) insRef).getType())
                            && !ourTypes.contains(((TypeReference) insRef).getType())) {
                        System.out.println("MISSING TYPE: " + ((TypeReference) insRef).getType());
                        missing++;
                    }
                }
                for (TryBlock<? extends ExceptionHandler> tb : impl.getTryBlocks()) {
                    for (ExceptionHandler eh : tb.getExceptionHandlers()) {
                        if (eh.getExceptionType() != null && eh.getExceptionType().startsWith("Llol/stripes/groot/")
                                && !ourTypes.contains(eh.getExceptionType())) {
                            System.out.println("MISSING CATCH TYPE: " + eh.getExceptionType());
                            missing++;
                        }
                    }
                }
                patchedImpl = new ImmutableMethodImplementation(
                        impl.getRegisterCount(), rewritten, impl.getTryBlocks(), impl.getDebugItems());
            }
            methods.add(new ImmutableMethod(m.getDefiningClass(), m.getName(), m.getParameters(),
                    m.getReturnType(), m.getAccessFlags(), m.getAnnotations(),
                    m.getHiddenApiRestrictions(), patchedImpl));
        }
        System.out.println("Rooter methods: " + methods.size() + ", rebranded strings: " + rebranded
                + ", missing references: " + missing);
        if (missing != 0) throw new IllegalStateException("reference mismatch");

        List<Method> direct = new ArrayList<>();
        List<Method> virtual = new ArrayList<>();
        for (Method m : methods) {
            int a = m.getAccessFlags();
            if ((a & 0x0008) != 0 || (a & 0x0002) != 0 || (a & 0x10000) != 0) direct.add(m);
            else virtual.add(m);
        }
        ClassDef replacement = new ImmutableClassDef(srcClass.getType(), srcClass.getAccessFlags(),
                srcClass.getSuperclass(), srcClass.getInterfaces(), srcClass.getSourceFile(),
                srcClass.getAnnotations(), srcClass.getStaticFields(), srcClass.getInstanceFields(),
                direct, virtual);

        Set<ClassDef> classes = new HashSet<>();
        for (ClassDef cd : ours.getClasses()) {
            classes.add(cd.getType().equals(ROOTER) ? replacement : cd);
        }
        DexFile result = new DexFile() {
            @Override public Set<? extends ClassDef> getClasses() { return classes; }
            @Override public Opcodes getOpcodes() { return opcodes; }
        };
        DexFileFactory.writeDexFile(args[3], result);
        System.out.println("wrote " + args[3]);
    }

    private static ClassDef find(DexFile dex, String type) {
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().equals(type)) return cd;
        }
        return null;
    }

    private static boolean isOwn(String type) {
        return type.startsWith("Llol/stripes/groot/") || type.startsWith("Lcom/trinadhthatakula/wadb/");
    }

    private static String key(String owner, String name, String type) {
        return owner + ";" + name + ":" + type;
    }

    private static String mkey(String owner, String name, String ret, String params) {
        return key(owner, name, "(" + params + ")" + ret);
    }

    private static String join(List<? extends CharSequence> items) {
        StringBuilder sb = new StringBuilder();
        for (CharSequence t : items) sb.append(t);
        return sb.toString();
    }
}
