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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.watabou.utils.Point;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NoReward;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.AmbitiousImpRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.BlacksmithRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.RitualSiteRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.LaboratoryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.PitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

//Mod: helpers for the level generation challenges
public class TcpdLevelGen {

	//the tilemap renderer indexes vertices with unsigned shorts, levels can't be bigger than this
	public static final int SIZE_LIMIT = 16383;

	//quest floors with their own layouts (mines, vault) aren't altered by size challenges
	public static boolean applies(){
		return Dungeon.branch == 0;
	}

	public static float roomSizeMult(){
		return applies() ? Challenges.roomSizeMult() : 1f;
	}

	public static float roomCountMult(){
		return applies() ? Challenges.nRoomsMult() : 1f;
	}

	public static boolean linear(){
		return applies() && Challenges.LINEAR.enabled();
	}

	//whether challenges change the layout in ways which might make building fail
	public static boolean altersLayout(){
		return linear() || roomSizeMult() != 1f || roomCountMult() != 1f
				|| (applies() && Challenges.BIGGER_LEVELS.enabled());
	}

	public static int standardRooms( int standards ){
		float mult = roomCountMult();
		if (mult == 1f) return standards;
		//builders need at least a couple of standard rooms to work with
		return Math.max(2, (int)(standards * mult));
	}

	//whether a room can be left out of a floor which is too big
	public static boolean removable( Room r ){
		return r instanceof StandardRoom
				&& !r.isEntrance() && !r.isExit()
				&& !(r instanceof BlacksmithRoom) && !(r instanceof RitualSiteRoom);
	}

	//These rooms update run state when they are created, so they are carried over when
	// generation of a floor is restarted, as they would not be created again
	private static final ArrayList<Room> keptRooms = new ArrayList<>();
	private static int keptDepth = -1;

	public static void keepRooms( ArrayList<Room> rooms ){
		keptRooms.clear();
		keptDepth = Dungeon.depth;
		for (Room r : rooms){
			if (r instanceof PitRoom || r instanceof LaboratoryRoom
					|| r instanceof BlacksmithRoom || r instanceof AmbitiousImpRoom){
				//a fresh copy, so no state from the failed attempt remains
				keptRooms.add(Reflection.newInstance(r.getClass()));
			}
		}
	}

	public static ArrayList<Room> takeKeptRooms(){
		ArrayList<Room> result = new ArrayList<>();
		if (keptDepth == Dungeon.depth) result.addAll(keptRooms);
		keptRooms.clear();
		return result;
	}

	//how many mobs a room which places its own should have, given mob count challenges
	public static int roomMobs( int base ){
		if (Dungeon.level instanceof VaultLevel) return base;
		float mult = Challenges.nMobsMultiplier();
		if (mult == 1f) return base;
		return (int)Math.max(base * Math.sqrt(mult), base + mult - 1);
	}

	public interface MobMaker {
		Mob make();
	}

	//Places additional room mobs on the given cells, in order.
	// Only the first 'rewarded' of them give the usual drops and exp.
	public static void addRoomMobs( Level level, ArrayList<Point> cells, int amount, int rewarded, MobMaker maker ){
		for (int i = 0; i < cells.size() && amount > 0; i++){
			int cell = level.pointToCell(cells.get(i));
			if (level.findMob(cell) != null) continue;

			Mob mob = maker.make();
			mob.pos = cell;
			level.mobs.add(mob);
			amount--;
			if (rewarded-- <= 0){
				Buff.affect(mob, NoReward.class);
			}
		}
	}

	//extra food (and torches, etc.) to go with bigger floors
	public static void addExtraSupplies( Level level ){
		if (Dungeon.bossLevel() || !applies() || !(level instanceof RegularLevel)) return;

		int amount = 1;
		float sizeMult = roomSizeMult();
		if (sizeMult != 1f || roomCountMult() != 1f){
			float enlarged = ((RegularLevel) level).enlargedFactor() * sizeMult;
			if (Challenges.GRINDING.enabled()){
				amount = Math.round(enlarged - 1) + 1;
			} else {
				amount = Math.round(enlarged - 1) / 2 + 1;
			}
		}

		//the first of each of these is already provided by regular generation
		for (int i = 1; i < amount; i++){
			level.addItemToSpawn(Generator.random(Generator.Category.FOOD));
			if (Challenges.DARKNESS.enabled()) level.addItemToSpawn(new Torch());
		}

		if (Challenges.DESERT.enabled()){
			for (int i = 0; i < Math.max(1, amount); i++){
				level.addItemToSpawn(new AquaBrew());
			}
		}
	}

}
