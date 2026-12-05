package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import io.netty.buffer.Unpooled;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;

/** Sparse persistence of storage contents: only occupied slots plus the slot count are stored. */
public class BackpackSparsePersistenceGameTests {
	private static final int SLOTS = 10240;

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static NonNullList<ItemStack> sample() {
		NonNullList<ItemStack> stacks = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		for (int i = 0; i < 50; i++) {
			stacks.set(i * 200 + 3, new ItemStack(i % 2 == 0 ? Items.COBBLESTONE : Items.DIRT, 1 + i));
		}
		return stacks;
	}

	private static int sizeOf(CompoundTag tag) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			NbtIo.write(tag, out);
		}
		return bytes.size();
	}

	private static void checkSame(NonNullList<ItemStack> expected, NonNullList<ItemStack> actual) {
		check(expected.size() == actual.size(), "size " + actual.size() + " != " + expected.size());
		for (int i = 0; i < expected.size(); i++) {
			check(ItemStack.matches(expected.get(i), actual.get(i)), "slot " + i + " differs: " + actual.get(i) + " vs " + expected.get(i));
		}
	}

	@GameTest
	public void sparseRoundTripAndSize(GameTestHelper helper) throws IOException {
		var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		NonNullList<ItemStack> stacks = sample();
		CompoundTag tag = (CompoundTag) ContainerContents.InventoryData.CODEC.encodeStart(ops, new ContainerContents.InventoryData(stacks)).getOrThrow();
		int bytes = sizeOf(tag);
		System.out.println("PERF sparse persistence 10240 slots/50 items nbtBytes=" + bytes);
		check(bytes < 3 * 1024, "sparse nbt is " + bytes + " bytes");
		check(tag.getInt("slots").orElse(-1) == SLOTS, "slot count missing");
		check(!tag.contains("stacks"), "legacy stacks list must not be written");
		checkSame(stacks, ContainerContents.InventoryData.CODEC.parse(ops, tag).getOrThrow().stacks());
		helper.succeed();
	}

	@GameTest
	public void legacyFormatStillLoads(GameTestHelper helper) {
		var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		NonNullList<ItemStack> stacks = NonNullList.withSize(40, ItemStack.EMPTY);
		stacks.set(5, new ItemStack(Items.DIAMOND, 7));
		stacks.set(39, new ItemStack(Items.STICK, 3));
		ListTag list = new ListTag();
		for (ItemStack stack : stacks) {
			list.add(ItemStack.OPTIONAL_CODEC.encodeStart(ops, stack).getOrThrow());
		}
		CompoundTag legacy = new CompoundTag();
		legacy.put("stacks", list);
		checkSame(stacks, ContainerContents.InventoryData.CODEC.parse(ops, legacy).getOrThrow().stacks());
		helper.succeed();
	}

	@GameTest
	public void sparseStreamCodec(GameTestHelper helper) {
		NonNullList<ItemStack> stacks = sample();
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		ContainerContents.InventoryData.STREAM_CODEC.encode(buf, new ContainerContents.InventoryData(stacks));
		int bytes = buf.readableBytes();
		System.out.println("PERF sparse stream 10240 slots/50 items bytes=" + bytes);
		check(bytes < 1024, "sparse stream is " + bytes + " bytes");
		checkSame(stacks, ContainerContents.InventoryData.STREAM_CODEC.decode(buf).stacks());
		helper.succeed();
	}
}
