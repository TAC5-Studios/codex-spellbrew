package com.tac5studios.codexspellbrew.table;

import com.tac5studios.codexspellbrew.attune.AttunedBlockEntity;
import com.tac5studios.codexspellbrew.attune.Attunement;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Only moves the floating book: it opens and turns towards whoever comes close. Nothing is stored. */
public class ArcaneTableBlockEntity extends AttunedBlockEntity {
    private static final double SEES_PLAYERS = 3.5;
    private static final float OPEN_SPEED = 0.08F;
    private static final float TURN_SPEED = 0.18F;
    private static final float IDLE_TURN = 0.018F;

    private int time;
    private float open;
    private float lastOpen;
    private float turn;
    private float lastTurn;
    private float page;
    private float lastPage;
    private float pageTarget;

    public ArcaneTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCANE_TABLE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }

    static void animate(Level level, BlockPos pos, BlockState state, ArcaneTableBlockEntity book) {
        book.time++;
        book.lastOpen = book.open;
        book.lastTurn = book.turn;
        book.lastPage = book.page;
        Player reader = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SEES_PLAYERS, false);
        if (reader != null && state.getValue(Attunement.AWAKE)) {
            float towards = (float) Mth.atan2(reader.getZ() - pos.getZ() - 0.5, reader.getX() - pos.getX() - 0.5);
            book.turn += Mth.wrapDegrees((towards - book.turn) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * TURN_SPEED;
            book.open = Math.min(1, book.open + OPEN_SPEED);
            if (level.random.nextInt(45) == 0) {
                book.pageTarget += level.random.nextBoolean() ? 1 : -1;
            }
        } else {
            book.turn += IDLE_TURN;
            book.open = Math.max(0, book.open - OPEN_SPEED);
        }
        book.page += Mth.clamp((book.pageTarget - book.page) * 0.2F, -0.15F, 0.15F);
    }

    public float time(float partialTick) {
        return time + partialTick;
    }

    public float open(float partialTick) {
        return Mth.lerp(partialTick, lastOpen, open);
    }

    public float turn(float partialTick) {
        return Mth.lerp(partialTick, lastTurn, turn);
    }

    public float page(float partialTick) {
        return Mth.lerp(partialTick, lastPage, page);
    }
}
