package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.client.model.TranscendenceModel;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceState.Motion;
import com.guoche.teyvat_equipment.state.StackDisplay;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Authored ordinary/max model with a spinning spindle; classification remains claymore. */
public final class TranscendenceRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation ORDINARY = ResourceLocation.fromNamespaceAndPath(TeyvatEquipment.MOD_ID,"textures/entity/a_teaspoon_of_transcendence_ordinary.png");
    private static final ResourceLocation UPGRADED = ResourceLocation.fromNamespaceAndPath(TeyvatEquipment.MOD_ID,"textures/entity/a_teaspoon_of_transcendence_max.png");
    private final Map<ItemStack, WeakReference<LivingEntity>> holders = new WeakHashMap<>();
    private final Map<LivingEntity, Spin> spins = new WeakHashMap<>();
    private TranscendenceModel ordinary, upgraded;
    private Object world;
    private static final class Spin {
        double time;
        float rotation;
        long e, q, boostUntil;
        Spin(double time,long e,long q) { this.time=time; this.rotation=(float)(time*.14);this.e=e;this.q=q; }
    }
    private static final class Instance { private static final TranscendenceRenderer VALUE = new TranscendenceRenderer(); }
    public static TranscendenceRenderer get() { return Instance.VALUE; }
    private TranscendenceRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
    public void trackHolder(ItemStack stack,LivingEntity holder) {
        if(holder!=null)holders.put(stack,new WeakReference<>(holder));
    }
    @Override public void onResourceManagerReload(ResourceManager resources) {
        ordinary=upgraded=null;holders.clear();spins.clear();world=null;
    }
    private float rotation(ItemStack stack,LivingEntity holder,double clock) {
        if(holder==null)return (float)(clock*.14);
        if(world!=holder.level()) { spins.clear();world=holder.level(); }
        var display = StackDisplay.read(stack);
        long e = display.skillReadyAt(), q = display.burstReadyAt();
        Spin spin=spins.computeIfAbsent(holder,p->new Spin(clock,e,q));
        if(e!=spin.e||q!=spin.q) { spin.e=e;spin.q=q;spin.boostUntil=(long)clock+14; }
        int phase = Motion.read(stack).phase();
        boolean firing = phase == Motion.FIRING;
        boolean charging = phase == Motion.CHARGING;
        float speed=firing?.8F:charging||holder.isUsingItem()?.42F:clock<spin.boostUntil?.54F:holder.swinging?.24F:.14F;
        double delta=Math.max(0,Math.min(5,clock-spin.time));
        spin.rotation+=(float)delta*speed;
        spin.time=clock;
        return spin.rotation;
    }
    @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,
            MultiBufferSource buffers,int light,int overlay) {

        Minecraft mc=Minecraft.getInstance();
        LivingEntity holder=holders.containsKey(stack)?holders.get(stack).get():null;
        if(holder==null&&context.firstPerson())holder=mc.player;
        float partial=mc.getTimer().getGameTimeDeltaPartialTick(false);
        double clock=mc.level==null?0:mc.level.getGameTime()+(double)partial;
        boolean hand=context.firstPerson()||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (hand && mc.level != null && Motion.read(stack).hiddenUntil() > mc.level.getGameTime()) return;
        pose.pushPose();
        pose.translate(.5F,.5F,.5F);
        if(context.firstPerson()||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
            pose.translate(0,Math.sin(clock*.1F)*.045F,0);
        render(WeaponGrowth.fullyUpgraded(stack), pose, buffers, light, overlay, rotation(stack, holder, clock),
                context == ItemDisplayContext.GUI);
        pose.popPose();
    }
    /** Render the complete sword around the authored item center, without any hand/display transform. */
    public void renderWeapon(boolean fullyUpgraded, PoseStack pose, MultiBufferSource buffers, int light, float clock, float activity) {
        render(fullyUpgraded, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                clock*(.14F+Math.max(0,activity)*.3F),false);
    }
    private void render(boolean max, PoseStack pose, MultiBufferSource buffers, int light, int overlay, float rotation, boolean gui) {
        if(max&&upgraded==null)upgraded=new TranscendenceModel(true);
        if(!max&&ordinary==null)ordinary=new TranscendenceModel(false);
        TranscendenceModel model=max?upgraded:ordinary;
        model.setupAnim(rotation);
        pose.pushPose();pose.scale(1,-1,-1);
        model.render(pose,buffers,gui?ModeledIconRenderType.unshaded(max?UPGRADED:ORDINARY):RenderType.entityTranslucentCull(max?UPGRADED:ORDINARY),gui?net.minecraft.client.renderer.LightTexture.FULL_BRIGHT:light,overlay);
        pose.popPose();
    }
}
