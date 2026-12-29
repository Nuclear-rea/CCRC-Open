import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
class Patch2 extends Patch {
 static final String glow=P+"LampGlow178";
 static final Bool LOW=v->v.visitInsn(ICONST_0);
 static void configure2(){
  configure();
  mark("FuelDisplay149","draw","text",1,ON);
  mark("Rods149","draw","text",1,LOW);mark("Rods149","draw","text",2,LOW);
  mark("Draw149","panel","text",1,ON);
  mark("PowerMeters150","digits","number",1,ON);
  mark("PowerMeters150","panel","chart",1,LOW);
  mark("Hardware152","display","text",1,ON);mark("Hardware152","filter","text",1,ON);
  mark("LeftDesk149","window","number",1,ON);
  mark("Mode149","draw","text",3,ON);
  mark("ThermalModule150","render","matrix",1,ON);
  mark("ThermalModule150","segment","box",1,ON);
  mark("Heat149","draw","dial",1,LOW);
  mark("Heat149","draw","text",5,LOW);mark("Heat149","draw","text",6,LOW);
  mark("Selector149","draw","box",4,LOW);
  mark("Hardware152","alarmKey","rect",2,LOW);mark("Hardware152","alarmKey","disc",2,LOW);
  mark("RightDesk149","alarms","text",1,LOW);
  mark("AlarmPanel151","panel","box",3,LOW);
  mark("PanelDraw","filter","box",5,LOW);
  mark("PumpView160","lamp","disc",1,local(6));
 }
 static byte[] patch2(String cls,byte[] input){
  var map=rules.get(cls);var hit=new HashSet<Target>();var r=new ClassReader(input);var w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);
  r.accept(new ClassVisitor(ASM9,w){
   public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] ex){
    var m=super.visitMethod(access,name,desc,sig,ex);
    return new MethodVisitor(ASM9,m){
     final Map<String,Integer> seen=new HashMap<>();
     public void visitMethodInsn(int code,String owner,String target,String descriptor,boolean itf){
      var where=new Target(name,target,seen.merge(target,1,Integer::sum));var check=map.get(where);
      if(check!=null){if(!descriptor.endsWith(")V")||!owner.startsWith(P)||!hit.add(where))throw new AssertionError(where);
       check.push(m);m.visitLdcInsn(check==LOW?((target.equals("dial")||target.equals("chart"))?144:96):128);m.visitMethodInsn(INVOKESTATIC,glow,"begin","(ZI)V",false);
      }
      super.visitMethodInsn(code,owner,target,descriptor,itf);
      if(cls.equals("AlarmPanel151")&&name.equals("panel")&&owner.equals(P+"PanelBatch163")&&target.equals("light"))m.visitMethodInsn(INVOKESTATIC,glow,"window","(I)I",false);
      if(check!=null){m.visitMethodInsn(INVOKESTATIC,glow,"end","()V",false);System.out.println(cls+" "+where+" "+owner+descriptor);}
     }
    };
   }
  },0);
  if(!hit.equals(map.keySet()))throw new AssertionError(cls+" incomplete "+hit);
  return w.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  configure2();try(var z=new ZipFile(args[0]);var out=new ZipOutputStream(Files.newOutputStream(Path.of("candidate2.jar")))){
   for(String k:rules.keySet())put(out,k,patch2(k,z.getInputStream(z.getEntry(P+k+".class")).readAllBytes()));
   for(String helper:List.of("Lamp178","LampGlow178"))put(out,helper,Files.readAllBytes(Path.of("classes2/"+P+helper+".class")));
  }
 }
}
