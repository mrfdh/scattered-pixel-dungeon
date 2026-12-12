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

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

//A level pack whose main path is a fixed list of floors, built once per run and saved with it.
public abstract class LinearLevelPack extends LevelPack {

	private List<Marker> markers = new ArrayList<>();
	//depth -> position in markers
	private final HashMap<Integer, Integer> positions = new HashMap<>();
	private int maxDepth;

	protected abstract List<Marker> build();

	@Override
	public void init(){
		setMarkers(build());
	}

	protected void setMarkers( List<Marker> list ){
		if (list.isEmpty()){
			throw new IllegalArgumentException("A level pack needs at least one floor");
		}
		markers = new ArrayList<>(list);
		positions.clear();
		maxDepth = 0;
		for (int i = 0; i < markers.size(); i++){
			int depth = markers.get(i).depth();
			if (depth <= 0){
				throw new IllegalArgumentException("Floor depths must be positive, got " + depth);
			}
			if (positions.put(depth, i) != null){
				throw new IllegalArgumentException("Depth " + depth + " appears twice in the level pack");
			}
			maxDepth = Math.max(maxDepth, depth);
		}
	}

	@Override
	public Marker marker( int depth ){
		Integer pos = positions.get(depth);
		return pos == null ? null : markers.get(pos);
	}

	@Override
	public List<Marker> markers(){
		return Collections.unmodifiableList(markers);
	}

	@Override
	public int firstDepth(){
		return markers.get(0).depth();
	}

	@Override
	public int nextDepth( int depth ){
		Integer pos = positions.get(depth);
		if (pos != null){
			if (pos + 1 < markers.size()) return markers.get(pos + 1).depth();
			//past the last floor: a dead end, as upstream does below floor 26
			return maxDepth + 1;
		}
		if (depth <= 0) return firstDepth();
		return depth + 1;
	}

	@Override
	public int prevDepth( int depth ){
		Integer pos = positions.get(depth);
		if (pos != null){
			if (pos > 0) return markers.get(pos - 1).depth();
			return 0;
		}
		//past the end (dead ends), walk back up to the last floor
		if (depth > maxDepth) return depth - 1 > maxDepth ? depth - 1 : markers.get(markers.size() - 1).depth();
		return Math.max(0, depth - 1);
	}

	@Override
	public int order( int depth ){
		Integer pos = positions.get(depth);
		if (pos != null) return pos;
		//dead ends past the last floor
		if (depth > maxDepth) return markers.size() - 1 + (depth - maxDepth);
		//the surface, or a depth this pack skips
		return -1;
	}

	private static final String MARKERS = "markers";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( MARKERS, markers );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		ArrayList<Marker> list = new ArrayList<>();
		for (Bundlable b : bundle.getCollection( MARKERS )){
			list.add( (Marker) b );
		}
		setMarkers( list );
	}
}
