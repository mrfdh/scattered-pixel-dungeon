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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTrap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public abstract class Trap implements Bundlable {

	//trap colors
	public static final int RED     = 0;
	public static final int ORANGE  = 1;
	public static final int YELLOW  = 2;
	public static final int GREEN   = 3;
	public static final int TEAL    = 4;
	public static final int VIOLET  = 5;
	public static final int WHITE   = 6;
	public static final int GREY    = 7;
	public static final int BLACK   = 8;

	//trap shapes
	public static final int DOTS        = 0;
	public static final int WAVES       = 1;
	public static final int GRILL       = 2;
	public static final int STARS       = 3;
	public static final int DIAMOND     = 4;
	public static final int CROSSHAIR   = 5;
	public static final int LARGE_DOT   = 6;

	//Mod: trap types which Chaotic Construction picks from, duplicates are weighting
	private static final Class<?>[] CHAOTIC_TRAPS = new Class[]{
			AlarmTrap.class, BlazingTrap.class, BurningTrap.class,
			AlarmTrap.class, BlazingTrap.class, BurningTrap.class,
			ChillingTrap.class, ConfusionTrap.class, CorrosionTrap.class,
			CursedWandTrap.class, CursingTrap.class, DisarmingTrap.class,
			DisintegrationTrap.class, DistortionTrap.class, ExplosiveTrap.class,
			FlashingTrap.class, FlockTrap.class, FrostTrap.class,
			GatewayTrap.class, GeyserTrap.class, GrimTrap.class,
			GrippingTrap.class, GuardianTrap.class, OozeTrap.class,
			PitfallTrap.class, PoisonDartTrap.class, RockfallTrap.class,
			ShockingTrap.class, StormTrap.class, SummoningTrap.class,
			TeleportationTrap.class, TenguDartTrap.class, ToxicTrap.class,
			WarpingTrap.class, WeakeningTrap.class, WornDartTrap.class
	};

	//Mod: swaps out traps which are too strong (or broken) for the current region
	public static Trap adjustTrap( Trap t ){
		int chapter = (Dungeon.scalingDepth()-1)/5;
		//no grim traps before halls
		if (chapter < 4 && t instanceof GrimTrap)           t = new DisintegrationTrap();
		//no disintegration or distortion before city
		if (chapter < 3 && t instanceof DisintegrationTrap) t = new CursedWandTrap();
		if (chapter < 3 && t instanceof DistortionTrap)     t = new SummoningTrap();
		//no tengu traps before caves
		if (chapter < 2 && t instanceof TenguDartTrap)      t = new CursedWandTrap();
		//gateway doesn't work with randomization
		if (t instanceof GatewayTrap)                       t = new TeleportationTrap();
		return t;
	}

	public int color;
	public int shape;

	public int pos;
	public boolean reclaimed = false; //if this trap was spawned by reclaim trap

	public boolean visible;
	public boolean active = true;
	public boolean disarmedByActivation = !Challenges.REPEATER.enabled();
	//Mod: trap sits on top of another terrain, see TrapTerrain
	public boolean overlay = false;
	//Mod: guards against repeating traps re-triggering themselves
	private boolean activating = false;
	
	public boolean canBeHidden = true;
	public boolean canBeSearched = true;

	//whether this trap should avoid being placed in enclosed areas like hallways
	public boolean avoidsClosedSpaces = false;

	public Trap set(int pos){
		this.pos = pos;
		applyChallengedSprite();
		return this;
	}

	public Trap reveal() {
		visible = true;
		applyChallengedSprite();
		TrapTerrain.refresh(Dungeon.level, this);
		GameScene.updateMap(pos);
		return this;
	}

	//Mod: permanently inactive decorative vents keep their own appearance and name under Indifferent Design
	private boolean isDecorative(){
		return this instanceof VaultLevel.VaultFlameTrap || this instanceof ToxicGasRoom.ToxicVent;
	}

	//Mod: all traps look the same on Indifferent Design
	private void applyChallengedSprite(){
		if (Challenges.INDIFFERENT_DESIGN.enabled() && !isDecorative()){
			Random.pushGenerator(Dungeon.seedCurDepth());
				color = Random.Int(8);
				shape = Random.Int(7);
			Random.popGenerator();
		}
	}

	public Trap hide() {
		if (canBeHidden) {
			visible = false;
			TrapTerrain.refresh(Dungeon.level, this);
			GameScene.updateMap(pos);
			return this;
		} else {
			return reveal();
		}
	}

	public void trigger() {
		if (active && !activating) {
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play(Assets.Sounds.TRAP);
			}
			//Mod: quest mechanics aren't altered by the trap challenges
			boolean scripted = this instanceof GnollRockfallTrap || Dungeon.level instanceof VaultLevel;
			boolean chaotic = !scripted && Challenges.CHAOTIC_CONSTRUCTION.enabled();
			if ((disarmedByActivation || chaotic) && (scripted || !Challenges.REPEATER.enabled())) disarm();
			Dungeon.level.discover(pos);
			Bestiary.setSeen(getClass());
			Bestiary.countEncounter(getClass());

			activating = true;
			if (!scripted && Challenges.DUPLICATOR.enabled()) duplicate(2);
			if (chaotic) {
				activateRandomTraps();
			} else {
				activateAsTrap();
			}
			activating = false;
		}
	}

	//Mod: Duplicator, places copies of this trap elsewhere on the floor
	private void duplicate( int amount ){
		if (getClass().isAnonymousClass()) return;
		for (int i = 0; i < amount; i++){
			int cell = TrapTerrain.randomTrapCell(Dungeon.level);
			if (cell == -1) return;
			Trap copy = copy();
			if (copy == null) return;
			copy.active = true;
			copy.visible = true;
			TrapTerrain.place(Dungeon.level, copy, cell);
		}
	}

	//a fresh copy of this trap, with the same state
	protected Trap copy(){
		Trap t = Reflection.newInstance(getClass());
		if (t != null) {
			Bundle b = new Bundle();
			storeInBundle(b);
			t.restoreFromBundle(b);
		}
		return t;
	}

	//Mod: Chaotic Construction, activates random trap(s) instead of this one
	private void activateRandomTraps(){
		//consistent per floor
		Random.pushGenerator(Dungeon.seedCurDepth() + pos);
			int repeats = Challenges.TRAP_TESTING_FACILITY.enabled() ? Random.NormalIntRange(2, 5) : 1;
			Class<?>[] picked = new Class[repeats];
			for (int i = 0; i < repeats; i++){
				picked[i] = CHAOTIC_TRAPS[Random.Int(CHAOTIC_TRAPS.length)];
			}
		Random.popGenerator();
		for (Class<?> cls : picked){
			Trap t = adjustTrap((Trap) Reflection.newInstance(cls));
			t.pos = pos;
			t.activateAsTrap();
		}
	}

	//Mod: use activateAsTrap for actual traps, calling this directly is for items which borrow a trap's effect
	public abstract void activate();

	//Mod: everything this causes counts as made by a trap, see TrapDamage
	public final void activateAsTrap(){
		TrapDamage.runAsAftermath( this::activate );
	}

	public void disarm(){
		active = false;
		Dungeon.level.disarmTrap(pos);
	}

	//returns the depth value the trap should use for determining its power
	//If the trap is part of the level, it should use the true depth
	//If it's not part of the level (e.g. effect from reclaim trap), use scaling depth
	protected int scalingDepth(){
		return (reclaimed || Dungeon.level.traps.get(pos) != this) ? Dungeon.scalingDepth() : Dungeon.depth;
	}

	public String name(){
		if (Challenges.INDIFFERENT_DESIGN.enabled() && !isDecorative()) return Messages.get(this, "name_unknown");
		return Messages.get(this, "name");
	}

	public String desc() {
		String desc = "";
		if (!active){
			desc += Messages.get(WndInfoTrap.class, "inactive") + "\n\n";
		}
		desc += Messages.get(this, Challenges.INDIFFERENT_DESIGN.enabled() && !isDecorative() ? "desc_unknown" : "desc");
		return desc;
	}

	private static final String POS	= "pos";
	private static final String VISIBLE	= "visible";
	private static final String ACTIVE = "active";
	private static final String OVERLAY = "overlay";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		visible = bundle.getBoolean( VISIBLE );
		if (bundle.contains(ACTIVE)){
			active = bundle.getBoolean(ACTIVE);
		}
		overlay = bundle.getBoolean(OVERLAY);
		applyChallengedSprite();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		bundle.put( VISIBLE, visible );
		bundle.put( ACTIVE, active );
		bundle.put( OVERLAY, overlay );
	}

	//this buff is used to keep track of hazards recently affecting a character
	public static class HazardAssistTracker extends FlavourBuff{
		public static final float DURATION = 50f;
	}
}
