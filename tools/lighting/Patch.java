import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;

// Add emission only around a single draw call. Pin the transformed binary in build.py.
public class Patch implements Opcodes {
 static final String P="com/cc_rc/block/console/";
 interface Bool { void push(MethodVisitor v); }
 static final Bool ON=v->v.visitInsn(ICONST_1);
 static Bool local(int i){return v->v.visitVarInsn(ILOAD,i);}
 static void helper(MethodVisitor v,String name,String desc){v.visitMethodInsn(INVOKESTATIC,P+"Lamp178",name,desc,false);}
 static void lit(MethodVisitor v){v.visitMethodInsn(INVOKESTATIC,P+"PanelBatch163","lit","(Z)V",false);}
 static Bool color(String name){return v->{v.visitInsn(DUP);helper(v,name,"(I)Z");};}
 static Bool equalsInt(int i,int n){return v->{v.visitVarInsn(ILOAD,i);v.visitLdcInsn(n);helper(v,"selected","(II)Z");};}
 record Target(String caller,String callee,int ordinal){}
 static final Map<String,Map<Target,Bool>> rules=new LinkedHashMap<>();
 static void mark(String cl,String method,String call,int n,Bool check){rules.computeIfAbsent(cl,x->new LinkedHashMap<>()).put(new Target(method,call,n),check);}
 static void configure(){
  // Side desks: identical state condition for full geometry and distance-reduced cap.
  mark("DieselLook","paint","disc",4,v->{v.visitVarInsn(ALOAD,0);v.visitFieldInsn(GETFIELD,P+"ConsoleBusBlockEntity$CompEntry","state","J");helper(v,"nonzero","(J)Z");});
  mark("Perf145","lamp","cap",2,local(5));
  mark("PanelDraw","selector","disc",2,v->{v.visitVarInsn(ILOAD,8);v.visitVarInsn(ILOAD,6);helper(v,"selected","(II)Z");});
  mark("Handle141","draw","disc",2,local(10));
  // Standalone red/green pairs and key-switch pilot.
  mark("Hardware152","module","box",5,local(11));
  mark("Hardware152","module","disc",2,v->{v.visitVarInsn(ILOAD,2);helper(v,"unlocked","(I)Z");});
  mark("RightDesk149","lamp","disc",2,local(9));
  mark("LeftDesk149","selector","disc",2,v->{v.visitVarInsn(ILOAD,7);v.visitVarInsn(ILOAD,5);helper(v,"left","(IZ)Z");});
  mark("Mode149","draw","disc",2,local(11));
  mark("Selector149","draw","disc",2,color("pilot"));
  mark("Selector149","draw","disc",3,ON); // already inside if(selected)
  // The four independently switched lenses of each of the 97 rod indicators.
  String c="FuelDisplay149$Indicators";
  mark(c,"lenses","box",1,equalsInt(2,100));mark(c,"lenses","box",2,equalsInt(2,0));
  mark(c,"lenses","box",3,local(3));mark(c,"lenses","box",4,local(4));mark(c,"lenses","face",1,local(3));
  mark("ThermalModule150","indicator","box",2,local(1));mark("ThermalModule150","indicator","box",3,local(1));
  mark("Heat149","alarm","box",3,local(11));
  mark("TurbineView161","scope","dot",3,v->{v.visitVarInsn(ILOAD,1);v.visitVarInsn(ILOAD,2);v.visitInsn(IAND);});
  mark("ChiefMeters167","phone","slab",7,local(4));
  mark("ChiefLeft167","controls","disc",3,color("warning"));
 }
 static byte[] patch(String cls,byte[] input){
  var map=rules.get(cls);var hit=new HashSet<Target>();var r=new ClassReader(input);var w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);
  r.accept(new ClassVisitor(ASM9,w){
   public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] ex){
    var m=super.visitMethod(access,name,desc,sig,ex);
    return new MethodVisitor(ASM9,m){
     final Map<String,Integer> seen=new HashMap<>();
     public void visitMethodInsn(int code,String owner,String target,String descriptor,boolean itf){
      var where=new Target(name,target,seen.merge(target,1,Integer::sum));var check=map.get(where);
      if(check!=null){if(!descriptor.endsWith(")V")||!owner.startsWith(P)||!hit.add(where))throw new AssertionError(where);check.push(m);lit(m);}
      super.visitMethodInsn(code,owner,target,descriptor,itf);
      if(check!=null){m.visitInsn(ICONST_0);lit(m);System.out.println(cls+" "+where+" "+owner+descriptor);}
     }
    };
   }
  },0);
  if(!hit.equals(map.keySet()))throw new AssertionError(cls+" incomplete "+hit);
  return w.toByteArray();
 }
 static void put(ZipOutputStream out,String name,byte[] bytes)throws Exception{var entry=new ZipEntry(P+name+".class");entry.setTime(0);out.putNextEntry(entry);out.write(bytes);out.closeEntry();}
 public static void main(String[] args)throws Exception{
  configure();try(var z=new ZipFile(args[0]);var out=new ZipOutputStream(Files.newOutputStream(Path.of("patch.jar")))){
   for(String k:rules.keySet())put(out,k,patch(k,z.getInputStream(z.getEntry(P+k+".class")).readAllBytes()));
   put(out,"Lamp178",Files.readAllBytes(Path.of("classes/"+P+"Lamp178.class")));
  }
 }
}
