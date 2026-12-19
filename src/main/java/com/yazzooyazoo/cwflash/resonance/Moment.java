package com.yazzooyazoo.cwflash.resonance;

import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

/** One thing that happened at a place, such as a block being broken. */
public final class Moment {
    public enum Kind {
        BROKEN, PLACED, EXPLODED, DIED
    }

    public final Kind kind;
    public final BlockPos pos;
    /** The block that was there. Air if something died. */
    public final IBlockState state;
    /** What died, if anything did. */
    public final EchoBody body;
    private final ITextComponent who;
    private final long time;

    private Moment(Kind kind, BlockPos pos, IBlockState state, EchoBody body, ITextComponent who, long time) {
        this.kind = kind;
        this.pos = pos;
        this.state = state;
        this.body = body;
        this.who = who;
        this.time = time;
    }

    static Moment block(Kind kind, World world, BlockPos pos, IBlockState state, ITextComponent who) {
        return new Moment(kind, pos, state, null, who, world.getTotalWorldTime());
    }

    static Moment death(World world, BlockPos pos, EchoBody body, ITextComponent deathMessage) {
        return new Moment(Kind.DIED, pos, Blocks.AIR.getDefaultState(), body, deathMessage, world.getTotalWorldTime());
    }

    /** For example "5 min ago: Alex broke Glass". */
    ITextComponent describe(long now) {
        ITextComponent what = kind == Kind.DIED ? who
                : new TextComponentTranslation("message.cwflash.moment." + kind.name().toLowerCase(), who, blockName());
        long minutes = (now - time) / (60 * 20);
        ITextComponent when = minutes < 1 ? new TextComponentTranslation("message.cwflash.moment.just_now")
                : new TextComponentTranslation("message.cwflash.moment.minutes_ago", minutes);
        ITextComponent line = new TextComponentString("").appendSibling(when).appendText(": ").appendSibling(what);
        line.getStyle().setColor(TextFormatting.LIGHT_PURPLE);
        return line;
    }

    private ITextComponent blockName() {
        ItemStack stack = new ItemStack(state.getBlock(), 1, state.getBlock().damageDropped(state));
        return stack.isEmpty() ? new TextComponentTranslation(state.getBlock().getUnlocalizedName() + ".name") : stack.getTextComponent();
    }

    public void write(ByteBuf buffer) {
        buffer.writeByte(kind.ordinal());
        buffer.writeLong(pos.toLong());
        if (kind == Kind.DIED) {
            body.write(buffer);
        } else {
            buffer.writeInt(Block.getStateId(state));
        }
    }

    public static Moment read(ByteBuf buffer) {
        Kind kind = Kind.values()[buffer.readByte()];
        BlockPos pos = BlockPos.fromLong(buffer.readLong());
        return kind == Kind.DIED ? new Moment(kind, pos, Blocks.AIR.getDefaultState(), EchoBody.read(buffer), null, 0)
                : new Moment(kind, pos, Block.getStateById(buffer.readInt()), null, null, 0);
    }
}
