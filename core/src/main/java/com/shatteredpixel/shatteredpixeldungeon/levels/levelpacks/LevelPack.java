/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Too Cruel Pixel Dungeon
 * Copyright (C) 2021-2022 TrashboxBobylev, Dreamfools and contributors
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

package com.shatteredpixel.shatteredpixeldungeon.levels.levelpacks;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Countdown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//Decides the order of the floors of the main path (branch 0) and what each floor is.
//Floors are identified by their vanilla depth (Dungeon.depth), see docs/tcpd-port/levelpacks.md.
//Branches other than 0 are not ordered by the pack: they are reached through explicit
// LevelTransitions (e.g. the blacksmith's mines, the imp's vault) and keep upstream's behaviour.
public abstract class LevelPack implements Bundlable {

	//the pack used for a new run
	public static LevelPack forRun(){
		return new DefaultLevelPack();
	}

	//builds the pack, called once when a run starts
	public abstract void init();

	//region ordering primitives

	//floor at that depth, or null if the main path of this pack has no such floor
	public abstract Marker marker( int depth );

	//all floors of the main path, in order
	public abstract List<Marker> markers();

	//depth of the floor where a run starts
	public abstract int firstDepth();

	//depth reached by taking the regular exit of that floor.
	// past the last floor this is depth+1 (a dead end, as upstream)
	public abstract int nextDepth( int depth );

	//depth reached by taking the regular entrance of that floor, 0 means the surface
	public abstract int prevDepth( int depth );

	//position of that depth along the main path: 0 is the first floor, -1 the surface
	public abstract int order( int depth );

	//endregion

	public boolean isFirst( int depth ){
		return depth == firstDepth();
	}

	//true if a is further down the main path than b
	public boolean isDeeper( int a, int b ){
		return order(a) > order(b);
	}

	public int compare( int a, int b ){
		return Integer.compare(order(a), order(b));
	}

	//region floor properties

	public Class<? extends Level> levelClass( int depth, int branch ){
		Marker m = marker(depth);
		if (m == null) return DeadEndLevel.class;
		if (branch == 0) return m.levelClass();
		//quest sub-floors hang off non-boss floors of their chapter
		if (branch == 1 && !m.boss() && m.customLevel() == null) return m.chapter().branchLevel();
		return DeadEndLevel.class;
	}

	public Level newLevel( int depth, int branch ){
		return Reflection.newInstance(levelClass(depth, branch));
	}

	public boolean bossLevel( int depth ){
		Marker m = marker(depth);
		return m != null && m.boss();
	}

	public boolean shopLevel( int depth ){
		Marker m = marker(depth);
		return m != null && m.shop();
	}

	//the name players see for that floor. Hook for AMNESIA / HEADSTART / WARM_WELCOME naming (T3.B)
	public String displayName( int depth, int branch ){
		Marker m = marker(depth);
		return m != null ? m.displayName() : Integer.toString(depth);
	}

	//puts the floor's displayed name in place of its depth in an already formatted text (T3.B)
	public String relabel( String text, int depth ){
		String name = displayName(depth, 0);
		String number = Integer.toString(depth);
		return name.equals(number) ? text : text.replace(number, name);
	}

	public int amuletDepth(){
		for (Marker m : markers()){
			if (m.chapter() == Chapter.LAST) return m.depth();
		}
		return 26;
	}

	//endregion

	//region navigation helpers for items, traps and rooms

	//where falling from that floor (branch 0) leads
	public int pitFallTarget( int depth ){
		return nextDepth(depth);
	}

	//falls are allowed from non-boss floors whose next floor is a regular dungeon floor
	public boolean pitFallAllowed( int depth ){
		Marker cur = marker(depth);
		Marker target = marker(pitFallTarget(depth));
		return cur != null && !cur.boss() && target != null
				&& target.chapter() != Chapter.LAST && target.chapter() != Chapter.EMPTY;
	}

	//floor above, or the first floor when already on it
	public int prevOrFirstDepth( int depth ){
		if (isFirst(depth) || order(depth) < 0) return firstDepth();
		return prevDepth(depth);
	}

	//scroll of passage: first floor of the chapter of the floor above
	public int passageDepth( int depth ){
		int target = prevOrFirstDepth(depth);
		Marker m = marker(target);
		while (m != null && !isFirst(target)){
			Marker prev = marker(prevDepth(target));
			if (prev == null || prev.chapter() != m.chapter()) break;
			target = prev.depth();
			m = prev;
		}
		return target;
	}

	//up to `range` floors above that floor, closest last
	public ArrayList<Integer> depthsAbove( int depth, int range ){
		ArrayList<Integer> result = new ArrayList<>();
		int d = depth;
		while (result.size() < range && !isFirst(d) && order(d) > 0){
			d = prevDepth(d);
			result.add(0, d);
		}
		return result;
	}

	//cursed inter-floor teleport: one of the 10 floors above, closer floors more likely
	public int randomDepthAbove( int depth, int range ){
		ArrayList<Integer> depths = depthsAbove(depth, range);
		if (depths.isEmpty()) return depth;
		float[] chances = new float[depths.size()];
		for (int i = 0; i < chances.length; i++) chances[i] = i + 1;
		return depths.get(Random.chances(chances));
	}

	//floors from `deepest` up to the first one, deepest first. For journal listings (T3.B)
	public ArrayList<Integer> depthsUpTo( int deepest ){
		ArrayList<Integer> result = new ArrayList<>();
		for (Marker m : markers()){
			if (isDeeper(m.depth(), deepest)) break;
			result.add(m.depth());
		}
		Collections.reverse(result);
		return result;
	}

	//endregion

	//region limited drops. Upstream formulas, per vanilla depth.

	public boolean posNeeded(){
		int depth = Dungeon.depth;
		//2 POS each floor set
		int posLeftThisSet = 2 - (Dungeon.LimitedDrops.STRENGTH_POTIONS.count - (depth / 5) * 2);
		if (posLeftThisSet <= 0) return false;

		int floorThisSet = (depth % 5);

		//pos drops every two floors, (numbers 1-2, and 3-4) with a 50% chance for the earlier one each time.
		int targetPOSLeft = 2 - floorThisSet/2;
		if (floorThisSet % 2 == 1 && Random.Int(2) == 0) targetPOSLeft --;

		return targetPOSLeft < posLeftThisSet;
	}

	//FORBIDDEN_RUNES: upstream v4 removes every 2nd scroll in Level.create, so nothing changes here (D6)
	public boolean souNeeded(){
		int depth = Dungeon.depth;
		//3 SOU each floor set
		int souLeftThisSet = 3 - (Dungeon.LimitedDrops.UPGRADE_SCROLLS.count - (depth / 5) * 3);
		if (souLeftThisSet <= 0) return false;

		int floorThisSet = (depth % 5);
		//chance is floors left / scrolls left
		return Random.Int(5 - floorThisSet) < souLeftThisSet;
	}

	public boolean asNeeded(){
		int depth = Dungeon.depth;
		//1 AS each floor set
		int asLeftThisSet = 1 - (Dungeon.LimitedDrops.ARCANE_STYLI.count - (depth / 5));
		if (asLeftThisSet <= 0) return false;

		int floorThisSet = (depth % 5);
		//chance is floors left / scrolls left
		return Random.Int(5 - floorThisSet) < asLeftThisSet;
	}

	//one drop on floors 1-3 of the pack's starting chapter (shifted under HEADSTART)
	private boolean firstChapterEarlyDrop(){
		Marker first = marker(firstDepth());
		Marker cur = marker(Dungeon.depth);
		if (first == null || cur == null || cur.boss() || cur.chapter() != first.chapter()){
			return false;
		}
		return Random.Int(4 - cur.chapterProgression()) == 0;
	}

	public boolean intStoneNeeded(){
		return !Dungeon.LimitedDrops.INT_STONE.dropped() && firstChapterEarlyDrop();
	}

	public boolean trinketCataNeeded(){
		return !Dungeon.LimitedDrops.TRINKET_CATA.dropped() && firstChapterEarlyDrop();
	}

	public boolean labRoomNeeded(){
		//one laboratory each visited floor set, in floor 3 or 4, 1/2 chance each floor
		int depth = Dungeon.depth;
		Marker first = marker(firstDepth());
		int skippedChapters = first != null && first.chapter().region() > 0 ? first.chapter().region() - 1 : 0;
		int expectedLabs = 1 + depth / 5 - skippedChapters;
		if (expectedLabs > Dungeon.LimitedDrops.LAB_ROOM.count){
			int floorThisRegion = depth % 5;
			if (floorThisRegion >= 4 || (floorThisRegion == 3 && Random.Int(2) == 0)){
				return true;
			}
		}
		return false;
	}

	//endregion

	//region events

	//highest floor reached on branch 0 since the amulet was obtained, 0 if none yet
	private int amuletHighest = 0;

	//called by Dungeon.switchLevel every time the hero arrives on a level (including loads)
	public void onLevelEntered( int depth, int branch ){
		if (branch != 0 || !Statistics.amuletObtained) return;
		int highest = amuletHighest > 0 ? amuletHighest : amuletDepth();
		if (isDeeper(highest, depth)){
			amuletHighest = depth;
			onAmuletAscent(depth);
		}
	}

	//hook: the hero arrived on a floor deeper than any before
	public void onNewDeepestFloor( int depth ){
		startCountdown(Countdown.DESCEND_TIME);
	}

	//hook: the hero, carrying the amulet, arrived on a floor higher than any since obtaining it.
	public void onAmuletAscent( int depth ){
		startCountdown(Countdown.ASCEND_TIME);
	}

	//Mod: Countdown, never shortens the time already remaining
	private void startCountdown( float time ){
		if (Challenges.COUNTDOWN.enabled() && Dungeon.hero != null){
			Buff.prolong(Dungeon.hero, Countdown.class, time * Countdown.timeMultiplier());
		}
	}

	//endregion

	private static final String AMULET_HIGHEST = "amulet_highest";

	@Override
	public void storeInBundle( Bundle bundle ){
		bundle.put( AMULET_HIGHEST, amuletHighest );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		amuletHighest = bundle.getInt( AMULET_HIGHEST );
	}
}
