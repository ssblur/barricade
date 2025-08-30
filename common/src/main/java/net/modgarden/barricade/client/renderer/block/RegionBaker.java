package net.modgarden.barricade.client.renderer.block;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrierBlock;
import net.minecraft.world.level.block.Blocks;
import net.modgarden.barricade.mixin.client.BarrierBlockMixin;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

import static net.modgarden.barricade.client.renderer.block.BakedBarrierBlockRenderer.RENDER_TYPE;

/**
 * The class responsible for baking and rendering a {@link BakedRegion}.
 */
public interface RegionBaker {
	Supplier<String> label = () -> "region_baker_label";
	BakedRegion.CachedMultiBufferSource getBufferSource();
	default void render() {
		Minecraft mc = Minecraft.getInstance();
		GpuDevice device = RenderSystem.getDevice();
		RenderPipeline pipeline = ChunkSectionLayer.CUTOUT.pipeline();
		CommandEncoder commandEncoder = device.createCommandEncoder();
		if (mc.getMainRenderTarget().getColorTextureView() == null) return;
		try (RenderPass renderPass = commandEncoder.createRenderPass(
				label,
				mc.getMainRenderTarget().getColorTextureView(),
				OptionalInt.empty(),
				mc.getMainRenderTarget().getDepthTextureView(),
				OptionalDouble.empty()
		)) {
			BakedRegion.REGIONS.forEach((pos, region) -> {
				if (BakedRegion.DIRTY_REGIONS.contains(pos)) return;
				if (mc.getCameraEntity() == null) return;
				if (!mc.getCameraEntity().position().closerThan(pos.center(), mc.levelRenderer.getLastViewDistance())) {
					BakedRegion.REGIONS.remove(pos);
					return;
				}
				renderPass.setVertexBuffer(0, this.getBufferSource().getVertexBuffer(RENDER_TYPE));
				GpuBuffer indexBuffer = this.getBufferSource().getIndexBuffer(RENDER_TYPE);
				renderPass.setIndexBuffer(indexBuffer, VertexFormat.IndexType.INT);
				renderPass.drawIndexed(0, indexBuffer.size(), 0, 0);
			});
		}
	}

	void bake(BakedRegion.UploadContext context, BakedRegion.BakedRegionPos pos);
}
