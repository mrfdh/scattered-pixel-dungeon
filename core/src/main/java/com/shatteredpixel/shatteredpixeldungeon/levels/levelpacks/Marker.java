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
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

//One floor of the main path (branch 0) of a level pack.
//A floor is identified by its vanilla depth (the value of Dungeon.depth while on it), which
// also drives scaling, quests and save file names. A pack never contains the same depth twice.
public class Marker implements Bundlable {

	private int depth;
	private Chapter chapter = Chapter.EMPTY;
	private int chapterProgression;
	private boolean boss;
	private boolean shop;
	private String displayName = "";
	private Class<? extends Level> customLevel;

	//for bundling
	public Marker(){
	}

	public Marker( int depth, Chapter chapter, int chapterProgression, boolean boss ){
		this.depth = depth;
		this.chapter = chapter;
		this.chapterProgression = chapterProgression;
		this.boss = boss;
		this.displayName = Integer.toString(depth);
	}

	//a marker with the vanilla layout values for that depth
	public static Marker vanilla( int depth ){
		Chapter chapter = Chapter.fromDepth(depth);
		int progression = Chapter.progressionFromDepth(depth);
		boolean boss = depth >= 5 && depth <= 25 && progression == Chapter.FLOORS_PER_CHAPTER;
		Marker m = new Marker(depth, chapter, progression, boss);
		m.shop = depth == 6 || depth == 11 || depth == 16;
		return m;
	}

	public int depth(){
		return depth;
	}

	public Chapter chapter(){
		return chapter;
	}

	public int chapterProgression(){
		return chapterProgression;
	}

	public boolean boss(){
		return boss;
	}

	public boolean shop(){
		return shop;
	}

	public String displayName(){
		return displayName;
	}

	public Class<? extends Level> customLevel(){
		return customLevel;
	}

	public Class<? extends Level> levelClass(){
		if (customLevel != null) return customLevel;
		return boss ? chapter.bossLevel() : chapter.level();
	}

	public Marker setDepth( int depth ){
		this.depth = depth;
		return this;
	}

	public Marker setChapter( Chapter chapter ){
		this.chapter = chapter;
		return this;
	}

	public Marker setChapterProgression( int chapterProgression ){
		this.chapterProgression = chapterProgression;
		return this;
	}

	public Marker setBoss( boolean boss ){
		this.boss = boss;
		return this;
	}

	public Marker setShop( boolean shop ){
		this.shop = shop;
		return this;
	}

	public Marker setDisplayName( String displayName ){
		this.displayName = displayName;
		return this;
	}

	public Marker setCustomLevel( Class<? extends Level> customLevel ){
		this.customLevel = customLevel;
		return this;
	}

	@Override
	public boolean equals( Object o ){
		return o instanceof Marker && ((Marker) o).depth == depth;
	}

	@Override
	public int hashCode(){
		return depth;
	}

	@Override
	public String toString(){
		return "Marker{" + depth + " " + chapter + ":" + chapterProgression
				+ (boss ? " boss" : "") + (shop ? " shop" : "") + " '" + displayName + "'}";
	}

	private static final String DEPTH           = "depth";
	private static final String CHAPTER         = "chapter";
	private static final String PROGRESSION     = "progression";
	private static final String BOSS            = "boss";
	private static final String SHOP            = "shop";
	private static final String DISPLAY_NAME    = "display_name";
	private static final String CUSTOM_LEVEL    = "custom_level";

	@Override
	public void storeInBundle( Bundle bundle ){
		bundle.put( DEPTH, depth );
		bundle.put( CHAPTER, chapter );
		bundle.put( PROGRESSION, chapterProgression );
		bundle.put( BOSS, boss );
		bundle.put( SHOP, shop );
		bundle.put( DISPLAY_NAME, displayName );
		if (customLevel != null) bundle.put( CUSTOM_LEVEL, customLevel );
	}

	@Override
	@SuppressWarnings("unchecked")
	public void restoreFromBundle( Bundle bundle ){
		depth = bundle.getInt( DEPTH );
		chapter = bundle.getEnum( CHAPTER, Chapter.class );
		chapterProgression = bundle.getInt( PROGRESSION );
		boss = bundle.getBoolean( BOSS );
		shop = bundle.getBoolean( SHOP );
		displayName = bundle.getString( DISPLAY_NAME );
		customLevel = bundle.contains( CUSTOM_LEVEL ) ? bundle.getClass( CUSTOM_LEVEL ) : null;
	}
}
