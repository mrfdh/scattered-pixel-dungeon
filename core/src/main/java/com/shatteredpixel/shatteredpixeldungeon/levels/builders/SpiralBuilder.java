/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.builders;

import com.shatteredpixel.shatteredpixeldungeon.levels.TcpdLevelGen;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.watabou.utils.Random;

import java.util.ArrayList;

//Mod: the builder for the Linear challenge. Rooms are placed directly against each other
// along a path which slowly turns into a spiral, with no corridors and no extra connections.
public class SpiralBuilder extends RegularBuilder {

	private static final float REVOLUTIONS = 2.5f;

	@Override
	public ArrayList<Room> build(ArrayList<Room> rooms) {

		setupRooms(rooms);
		multiConnections.addAll(mainPathRooms);
		mainPathRooms.clear();

		if (entrance == null){
			return null;
		}

		float step = Math.min(90, 360 * REVOLUTIONS / Math.max(1, multiConnections.size()));
		float direction = Random.Int(4) * 90;
		ArrayList<Room> branchable = new ArrayList<>();

		entrance.setSize();
		entrance.setPos(-entrance.width()/2, -entrance.height()/2);
		branchable.add(entrance);

		if (shop != null) {
			placeRoom(rooms, entrance, shop, direction + 180f);
		}

		int roomsOnPath = (int)(multiConnections.size() * pathLength) + Random.chances(pathLenJitterChances);
		roomsOnPath = Math.min(roomsOnPath, multiConnections.size());

		Room curr = entrance;

		for (int i = 0; i <= roomsOnPath; i++) {

			direction += step;

			if (i == roomsOnPath && exit == null) {
				continue;
			}

			Room r = (i == roomsOnPath ? exit : multiConnections.get(i));
			float angle;
			int tries = 5;
			do {
				direction += Random.Float(-pathVariance, pathVariance);
				angle = placeRoom(rooms, curr, r, direction);
				tries--;
			} while (angle == -1 && tries > 0);

			if (angle == -1) {
				//drop the room if the floor can do without it
				if (!TcpdLevelGen.removable(r)) return null;
				r.clearConnections();
				multiConnections.remove(r);
				rooms.remove(r);
				roomsOnPath--;
				i--;
			} else {
				branchable.add(r);
				curr = r;
			}
		}

		ArrayList<Room> roomsToBranch = new ArrayList<>();
		for (int i = roomsOnPath; i < multiConnections.size(); i++) {
			roomsToBranch.add(multiConnections.get(i));
		}
		roomsToBranch.addAll(singleConnections);
		weightRooms(branchable);
		if (!createBranches(rooms, branchable, roomsToBranch, branchTunnelChances)) {
			return null;
		}

		findNeighbours(rooms);

		return rooms;
	}

}
