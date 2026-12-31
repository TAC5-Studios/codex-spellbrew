package com.tac5studios.codexspellbrew.command;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

/** Every node is registered at startup, whatever the feature switches say. */
public final class Permissions {
    public static final PermissionNode<Boolean> RELOAD = new PermissionNode<>(
            ResourceLocation.fromNamespaceAndPath("spellbrew", "reload"), PermissionTypes.BOOLEAN,
            (player, uuid, context) -> player != null && player.hasPermissions(3));

    public static final PermissionNode<Boolean> GIVE = new PermissionNode<>(
            ResourceLocation.fromNamespaceAndPath("spellbrew", "give"), PermissionTypes.BOOLEAN,
            (player, uuid, context) -> player != null && player.hasPermissions(2));

    public static final PermissionNode<Boolean> TOWER = new PermissionNode<>(
            ResourceLocation.fromNamespaceAndPath("spellbrew", "tower"), PermissionTypes.BOOLEAN,
            (player, uuid, context) -> player != null && player.hasPermissions(3));

    /** Seeing where the Celestial Stars are, and moving them. */
    public static final PermissionNode<Boolean> STARS = new PermissionNode<>(
            ResourceLocation.fromNamespaceAndPath("spellbrew", "stars"), PermissionTypes.BOOLEAN,
            (player, uuid, context) -> player != null && player.hasPermissions(3));

    /** Breaking Arcane blocks attuned to someone else, in creative mode. */
    public static final PermissionNode<Boolean> UNATTUNE = new PermissionNode<>(
            ResourceLocation.fromNamespaceAndPath("spellbrew", "unattune"), PermissionTypes.BOOLEAN,
            (player, uuid, context) -> player != null && player.hasPermissions(2));

    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void onGather(PermissionGatherEvent.Nodes event) {
        event.addNodes(RELOAD, GIVE, TOWER, STARS, UNATTUNE);
    }

    public static boolean has(ServerPlayer player, PermissionNode<Boolean> node) {
        return PermissionAPI.getPermission(player, node);
    }
}
