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

import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import java.util.List;

//The vanilla dungeon: sewers 1-5, prison 6-10, caves 11-15, city 16-20, halls 21-25, amulet 26.
//Without customisation this is exactly upstream's layout.
public class DefaultLevelPack extends LinearLevelPack {

	@Override
	protected List<Marker> build(){
		LinearLevelPackBuilder builder = new LinearLevelPackBuilder()
				.chapter( Chapter.SEWERS )
				.chapter( Chapter.PRISON )
				.chapter( Chapter.CAVES )
				.chapter( Chapter.CITY )
				.chapter( Chapter.HALLS )
				.amuletLevel();
		customize( builder );
		return builder.build();
	}

	//challenges that change the layout of the dungeon
	protected void customize( LinearLevelPackBuilder builder ){
		//each chapter starts with its boss floor
		if (Challenges.WARM_WELCOME.enabled()){
			builder.shift( Marker::boss, -4 );
		}
		//the run starts in the prison
		if (Challenges.HEADSTART.enabled()){
			builder.filter( m -> m.chapter() != Chapter.SEWERS );
		}
		//floors are then named by their position, not by their vanilla depth
		if (Challenges.WARM_WELCOME.enabled() || Challenges.HEADSTART.enabled()){
			builder.nameByPosition();
		}
		if (Challenges.AMNESIA.enabled()){
			builder.applyNamings( (m, position) -> "??" );
		}
	}

	//the depth a new run with these modifiers will start on, for use before the run exists
	public static int firstDepth( Modifiers modifiers ){
		boolean bossFirst = modifiers.isChallenged( Challenges.WARM_WELCOME.id );
		if (modifiers.isChallenged( Challenges.HEADSTART.id )){
			return bossFirst ? 10 : 6;
		}
		return bossFirst ? 5 : 1;
	}

}
