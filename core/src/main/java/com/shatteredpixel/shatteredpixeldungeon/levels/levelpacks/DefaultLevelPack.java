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

	//hook for challenges that change the layout of the dungeon. The mod did:
	// WARM_WELCOME: builder.shift( Marker::boss, -4 ), each chapter starts with its boss floor
	// HEADSTART:    builder.filter( m -> m.chapter() != Chapter.SEWERS ), the run starts in the prison
	// AMNESIA:      builder.applyNamings( (m, position) -> "??" )
	// with WARM_WELCOME or HEADSTART, floors were named by position: builder.nameByPosition()
	//TODO(tcpd-port T3.B) WARM_WELCOME, HEADSTART (and AMNESIA naming)
	protected void customize( LinearLevelPackBuilder builder ){
	}
}
