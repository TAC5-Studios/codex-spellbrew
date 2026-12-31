package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Asks the claim mods that are installed whether land belongs to somebody: Elements: Claims, FTB Chunks, Open Parties and Claims. */
public final class LandClaims {
    private interface Asker {
        boolean claimed(ServerLevel level, ChunkPos chunk) throws ReflectiveOperationException;
    }

    private interface Finder {
        Asker find() throws ReflectiveOperationException;
    }

    private static final List<Asker> ASKERS = new ArrayList<>();

    static {
        look("elements_claims", LandClaims::elements);
        look("ftbchunks", LandClaims::ftb);
        look("openpartiesandclaims", LandClaims::opac);
    }

    private static void look(String mod, Finder finder) {
        if (!ModList.get().isLoaded(mod)) {
            return;
        }
        try {
            ASKERS.add(finder.find());
        } catch (ReflectiveOperationException e) {
            CodexSpellbrew.LOGGER.warn("{} is installed but its API was not found, so its claims are not checked: {}", mod, e.toString());
        }
    }

    private static Asker elements() throws ReflectiveOperationException {
        Method claimed = Class.forName("com.tac5studios.elementsclaims.api.ClaimsAPI").getMethod("isClaimed", Level.class, BlockPos.class);
        return (level, chunk) -> (boolean) claimed.invoke(null, level, chunk.getMiddleBlockPosition(level.getSeaLevel()));
    }

    private static Asker ftb() throws ReflectiveOperationException {
        Method api = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI").getMethod("api");
        Method manager = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI$API").getMethod("getManager");
        Class<?> place = Class.forName("dev.ftb.mods.ftblibrary.math.ChunkDimPos");
        Method claim = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunkManager").getMethod("getChunk", place);
        Constructor<?> at = place.getConstructor(ResourceKey.class, int.class, int.class);
        return (level, chunk) -> claim.invoke(manager.invoke(api.invoke(null)), at.newInstance(level.dimension(), chunk.x, chunk.z)) != null;
    }

    private static Asker opac() throws ReflectiveOperationException {
        Class<?> api = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
        Method get = api.getMethod("get", MinecraftServer.class);
        Method manager = api.getMethod("getServerClaimsManager");
        Method claim = Class.forName("xaero.pac.common.server.claims.api.IServerClaimsManagerAPI").getMethod("get", ResourceLocation.class, int.class, int.class);
        return (level, chunk) -> claim.invoke(manager.invoke(get.invoke(null, level.getServer())), level.dimension().location(), chunk.x, chunk.z) != null;
    }

    public static boolean claimed(ServerLevel level, ChunkPos chunk) {
        for (Asker asker : ASKERS) {
            try {
                if (asker.claimed(level, chunk)) {
                    return true;
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // Rather nothing at all than something on somebody's land.
                CodexSpellbrew.LOGGER.warn("A claim mod could not be asked about {}: {}", chunk, e.toString());
                return true;
            }
        }
        return false;
    }

    private LandClaims() {
    }
}
