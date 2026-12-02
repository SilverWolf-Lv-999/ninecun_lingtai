package net.seraphina.ninecun_lingtai.common.ability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.seraphina.ninecun_lingtai.ModMain;

import java.util.ArrayList;
import java.util.List;

public final class PlayerSpaceRiftData {
    public static final int MAXIMUM_WAYPOINTS = 64;
    private static final String ROOT_KEY = ModMain.MOD_ID + ":space_rift_waypoints";

    private PlayerSpaceRiftData() {
    }

    public static List<SpaceRiftWaypoint> getWaypoints(Player player) {
        ListTag listTag = player.getPersistentData().getList(ROOT_KEY, Tag.TAG_COMPOUND);
        List<SpaceRiftWaypoint> waypoints = new ArrayList<>(listTag.size());
        for (int index = 0; index < listTag.size(); index++) {
            SpaceRiftWaypoint waypoint = SpaceRiftWaypoint.load(listTag.getCompound(index));
            if (waypoint != null) {
                waypoints.add(waypoint);
            }
        }
        return List.copyOf(waypoints);
    }

    public static boolean add(ServerPlayer player, SpaceRiftWaypoint waypoint) {
        List<SpaceRiftWaypoint> waypoints = new ArrayList<>(getWaypoints(player));
        if (waypoints.size() >= MAXIMUM_WAYPOINTS || waypoints.contains(waypoint)) {
            return false;
        }
        waypoints.add(waypoint);
        save(player, waypoints);
        return true;
    }

    public static boolean remove(ServerPlayer player, SpaceRiftWaypoint waypoint) {
        List<SpaceRiftWaypoint> waypoints = new ArrayList<>(getWaypoints(player));
        if (!waypoints.remove(waypoint)) {
            return false;
        }
        save(player, waypoints);
        return true;
    }

    public static void copy(Player original, Player clone) {
        CompoundTag originalData = original.getPersistentData();
        if (originalData.contains(ROOT_KEY, Tag.TAG_LIST)) {
            clone.getPersistentData().put(ROOT_KEY, originalData.getList(ROOT_KEY, Tag.TAG_COMPOUND).copy());
        }
    }

    private static void save(ServerPlayer player, List<SpaceRiftWaypoint> waypoints) {
        ListTag listTag = new ListTag();
        for (SpaceRiftWaypoint waypoint : waypoints) {
            listTag.add(waypoint.save());
        }
        player.getPersistentData().put(ROOT_KEY, listTag);
    }
}
