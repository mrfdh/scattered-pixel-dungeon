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

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.function.BiFunction;
import com.watabou.utils.function.Consumer;
import com.watabou.utils.function.Predicate;

import java.util.ArrayList;
import java.util.List;

//Builds the floor list of a LinearLevelPack.
//Floors keep their vanilla depth, so reordering or removing floors never changes what a floor is,
// only when it is reached.
public class LinearLevelPackBuilder {

	private final ArrayList<Marker> markers = new ArrayList<>();
	private Marker last;

	//region adding floors

	//one floor with the vanilla values of that depth
	public LinearLevelPackBuilder level( int depth ){
		last = Marker.vanilla(depth);
		markers.add(last);
		return this;
	}

	//all floors of a chapter in vanilla order, the last one being the boss floor
	public LinearLevelPackBuilder chapter( Chapter chapter ){
		int first = (chapter.region() - 1) * Chapter.FLOORS_PER_CHAPTER + 1;
		for (int i = 0; i < Chapter.FLOORS_PER_CHAPTER; i++){
			level(first + i);
		}
		return this;
	}

	//the amulet floor (depth 26)
	public LinearLevelPackBuilder amuletLevel(){
		return level(26);
	}

	//endregion

	//region changing floors

	//applies to the floor added last
	public LinearLevelPackBuilder action( Consumer<Marker> action ){
		action.accept(last);
		return this;
	}

	public LinearLevelPackBuilder forEach( Consumer<Marker> action ){
		for (Marker m : markers){
			action.accept(m);
		}
		return this;
	}

	public LinearLevelPackBuilder customLevel( Class<? extends Level> level ){
		last.setCustomLevel(level);
		return this;
	}

	//moves every matching floor by `amount` places (negative is earlier), keeping the others in order.
	// e.g. shift(Marker::boss, -4) puts each boss floor at the start of its chapter (WARM_WELCOME)
	public LinearLevelPackBuilder shift( Predicate<Marker> matcher, int amount ){
		ArrayList<Marker> result = new ArrayList<>(markers);
		ArrayList<Marker> moving = new ArrayList<>();
		for (Marker m : markers){
			if (matcher.test(m)) moving.add(m);
		}
		for (Marker m : moving){
			int from = result.indexOf(m);
			int to = from + amount;
			if (to < 0 || to >= result.size()){
				throw new IndexOutOfBoundsException("Shifting " + m + " by " + amount + " leaves the level pack");
			}
			result.remove(from);
			result.add(to, m);
		}
		markers.clear();
		markers.addAll(result);
		return this;
	}

	//keeps only the matching floors. e.g. filter(m -> m.chapter() != Chapter.SEWERS) (HEADSTART)
	public LinearLevelPackBuilder filter( Predicate<Marker> keep ){
		ArrayList<Marker> result = new ArrayList<>();
		for (Marker m : markers){
			if (keep.test(m)) result.add(m);
		}
		markers.clear();
		markers.addAll(result);
		last = markers.isEmpty() ? null : markers.get(markers.size() - 1);
		return this;
	}

	//sets every display name from (floor, 1-based position along the path)
	public LinearLevelPackBuilder applyNamings( BiFunction<Marker, Integer, String> naming ){
		for (int i = 0; i < markers.size(); i++){
			Marker m = markers.get(i);
			m.setDisplayName(naming.apply(m, i + 1));
		}
		return this;
	}

	//names floors by their position along the path (1, 2, 3, ...) instead of their vanilla depth
	public LinearLevelPackBuilder nameByPosition(){
		return applyNamings(( m, position ) -> Integer.toString(position));
	}

	//endregion

	public List<Marker> build(){
		return new ArrayList<>(markers);
	}
}
