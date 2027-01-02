package com.cc_rc.lighting;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.*;
import org.lytharalab.gfbs.main.api.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.util.RandomSource;
import java.util.*;
import net.minecraft.world.phys.*;

/** Two ceiling blocks share a fixture. Only the leading block casts the outer ring. */
@Mod.EventBusSubscriber(modid="cc_rc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class TripleLamp {
 static Fixture lamp;
 static Ray ray;
 static BlockEntityType<Emitter> type;
 static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
 static final BooleanProperty LIT=BlockStateProperties.LIT;
 static final ResourceLocation ID=ResourceLocation.parse("cc_rc:triple_lamp");

 @SubscribeEvent public static void register(RegisterEvent event){
  event.register(ForgeRegistries.Keys.BLOCKS, h->{
   h.register(ID,lamp=new Fixture());
   h.register(ResourceLocation.parse("cc_rc:triple_lamp_ray"),ray=new Ray());
  });
  event.register(ForgeRegistries.Keys.ITEMS, ID, ()->new BlockItem(lamp,new Item.Properties()));
  event.register(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES, ID,
   ()->type=BlockEntityType.Builder.of(Emitter::new,lamp).build(null));
 }

 @SubscribeEvent public static void tab(BuildCreativeModeTabContentsEvent event){
  if(event.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS ||
     event.getTabKey().location().equals(ResourceLocation.parse("cc_rc:decor")))
   event.accept(lamp.asItem());
 }

 @Mod.EventBusSubscriber(modid="cc_rc")
 public static final class Grid {
  @SubscribeEvent public static void changed(LampGridEvent e){
   for(var be:new ArrayList<>(active.keySet()))
    if(be!=null && be.getLevel()==e.level() && !be.isRemoved())
     e.level().scheduleTick(be.getBlockPos(),lamp,1);
  }
 }

 static final BooleanProperty END=BooleanProperty.create("end");
 static final Map<Emitter,Boolean> active=new WeakHashMap<>();
 public static final class Emitter extends BlockEntity {
  Emitter(BlockPos p, BlockState s){super(type,p,s);}
  public void onLoad(){super.onLoad();if(level instanceof ServerLevel w){active.put(this,true);w.scheduleTick(worldPosition,lamp,1);}}
  public void setRemoved(){super.setRemoved();if(level instanceof ServerLevel w){active.remove(this);release(w,worldPosition);}}
  public void onChunkUnloaded(){super.onChunkUnloaded();if(level instanceof ServerLevel w){active.remove(this);release(w,worldPosition);}}
 }
 static final int RANGE=24;
 static class Ray extends Block {
  Ray(){super(Properties.of().noCollission().noOcclusion().replaceable().noLootTable().strength(-1).pushReaction(PushReaction.DESTROY).lightLevel(s->15));}
  public RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
  public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return Shapes.empty();}
  public void onPlace(BlockState s,Level w,BlockPos p,BlockState old,boolean moving){if(!w.isClientSide)w.scheduleTick(p,this,100);}
  public void tick(BlockState s,ServerLevel w,BlockPos p,RandomSource r){
   if(owners(w).containsKey(p))w.scheduleTick(p,this,100);
   else w.removeBlock(p,false);
  }
 }
 // Reverse index prevents removing shared light when only one fixture goes dark.
 static final Map<ServerLevel,Map<BlockPos,Set<BlockPos>>> byLight=new WeakHashMap<>(),byLamp=new WeakHashMap<>();
 static Map<BlockPos,Set<BlockPos>> owners(ServerLevel w){return byLight.computeIfAbsent(w,a->new HashMap<>());}
 static void release(ServerLevel w,BlockPos p){apply(w,p,Set.of());}
 static void apply(ServerLevel w,BlockPos p,Set<BlockPos> next){
  var lamps=byLamp.computeIfAbsent(w,a->new HashMap<>());
  var sources=owners(w);
  var old=lamps.remove(p);
  if(old!=null)for(var q:old)if(!next.contains(q)){
   var users=sources.get(q);
   if(users!=null&&users.remove(p)&&users.isEmpty()){
    sources.remove(q);
    if(w.hasChunkAt(q)&&w.getBlockState(q).is(ray))w.removeBlock(q,false);
   }
  }
  if(!next.isEmpty())lamps.put(p,next);
  for(var q:next){
   sources.computeIfAbsent(q,a->new HashSet<>()).add(p);
   if(w.getBlockState(q).isAir())w.setBlock(q,ray.defaultBlockState(),2);
  }
 }
 static final int[][] ring={{7,0},{-7,0},{0,7},{0,-7},{6,6},{6,-6},{-6,6},{-6,-6}};
 static void shine(ServerLevel w,BlockPos p,boolean on){
  if(!on){release(w,p);return;}
  Set<BlockPos> next=new HashSet<>();
  int last=0;
  for(int i=1;i<=RANGE&&p.getY()-i>=w.getMinBuildHeight();i++){
   var q=p.below(i);var a=w.getBlockState(q);
   if(a.isAir()||a.is(ray))last=i;
   else if(!a.getCollisionShape(w,q).isEmpty())break;
  }
  for(int i=1;i<=last;i++)if(i%5==0||(i==last&&i%5>=3)){
   var q=p.below(i);var st=w.getBlockState(q);
   if(st.isAir()||st.is(ray))next.add(q);
  }
  var state=w.getBlockState(p);
  if(!state.getValue(END)&&last>=4){
   var d=state.getValue(FACING);
   var start=Vec3.atCenterOf(p).add(0,-.48,0);
   for(int depth=4;depth<=last+2;depth+=6){
    int drop=Math.min(last,depth);
    for(var off:ring){
     int x=off[0]+(off[0]*d.getStepX()>0?d.getStepX():0);
     int z=off[1]+(off[1]*d.getStepZ()>0?d.getStepZ():0);
     var q=p.offset(x,-drop,z);
     if(!w.hasChunksAt(new BlockPos(Math.min(p.getX(),q.getX()),q.getY(),Math.min(p.getZ(),q.getZ())),new BlockPos(Math.max(p.getX(),q.getX()),p.getY(),Math.max(p.getZ(),q.getZ()))))continue;
     var st=w.getBlockState(q);
     if(!st.isAir()&&!st.is(ray))continue;
     boolean clear=BlockGetter.traverseBlocks(start,Vec3.atCenterOf(q),w,(world,pos)->{
      if(pos.equals(p))return null;
      var block=world.getBlockState(pos);
      return block.getCollisionShape(world,pos).isEmpty()?null:Boolean.FALSE;
     },world->Boolean.TRUE);
     if(clear)next.add(q);
    }
    if(drop==last)break;
   }
  }
  apply(w,p,next);
 }
 public static class Fixture extends Block implements EntityBlock {
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
   return level.isClientSide?null:(w,p,s,be)->{if((w.getGameTime()+p.hashCode())%60==0)w.scheduleTick(p,this,1);};
  }
  public void tick(BlockState s,ServerLevel w,BlockPos p,RandomSource r){
   boolean on=LampServerAPI.getGrid(w).powered();
   if(s.getValue(LIT)!=on)w.setBlock(p,s.setValue(LIT,on),2);
   shine(w,p,on);
  }
  public void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving){
   if(!next.is(this)&&w instanceof ServerLevel server)shine(server,p,false);
   super.onRemove(s,w,p,next,moving);
  }
  static final VoxelShape NS=Shapes.or(box(1,3,0,15,7,16),box(5,7,5,11,16,11));
  static final VoxelShape EW=Shapes.or(box(0,3,1,16,7,15),box(5,7,5,11,16,11));
  public Fixture(){super(Properties.of().strength(.5f).sound(SoundType.METAL).noOcclusion().lightLevel(s->s.getValue(LIT)?15:0).pushReaction(PushReaction.BLOCK));registerDefaultState(defaultBlockState().setValue(END,false).setValue(LIT,false));}
  protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,LIT,END);}
  public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Emitter(p,s);}
  public BlockState getStateForPlacement(BlockPlaceContext c){
   var d=c.getHorizontalDirection();var w=c.getLevel();var p=c.getClickedPos();var q=p.relative(d);
   if(!w.getWorldBorder().isWithinBounds(q)||(!w.isEmptyBlock(q)&&!w.getBlockState(q).is(ray))||!w.getBlockState(q.above()).isFaceSturdy(w,q.above(),Direction.DOWN))return null;
   return defaultBlockState().setValue(FACING,d).setValue(END,false).setValue(LIT,false);
  }
  public boolean canSurvive(BlockState s,LevelReader w,BlockPos p){return w.getBlockState(p.above()).isFaceSturdy(w,p.above(),Direction.DOWN);}
  public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
   var q=p.relative(s.getValue(FACING));
   if(!w.isClientSide&&((!w.isEmptyBlock(q)&&!w.getBlockState(q).is(ray))||!w.setBlock(q,s.setValue(END,true),3)))w.destroyBlock(p,true);
  }
  public BlockState updateShape(BlockState s,Direction face,BlockState n,LevelAccessor w,BlockPos p,BlockPos q){
   boolean end=s.getValue(END);var d=s.getValue(FACING);
   if(face==Direction.UP&&!canSurvive(s,w,p))return Blocks.AIR.defaultBlockState();
   if(face==(end?d.getOpposite():d)&&(!n.is(this)||n.getValue(FACING)!=d||n.getValue(END)==end))return Blocks.AIR.defaultBlockState();
   return s;
  }
  public void playerWillDestroy(Level w,BlockPos p,BlockState s,net.minecraft.world.entity.player.Player player){
   if(!w.isClientSide&&player.isCreative()&&s.getValue(END)){
    var q=p.relative(s.getValue(FACING).getOpposite());var a=w.getBlockState(q);
    if(a.is(this)&&!a.getValue(END)&&a.getValue(FACING)==s.getValue(FACING))w.setBlock(q,Blocks.AIR.defaultBlockState(),35);
   }
   super.playerWillDestroy(w,p,s,player);
  }
  public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return s.getValue(FACING).getAxis()==Direction.Axis.X?EW:NS;}
  public BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
  public BlockState mirror(BlockState s,Mirror m){return s.setValue(FACING,m.mirror(s.getValue(FACING)));}
 }
}
