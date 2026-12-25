package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.LevelGenTest;
import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The "Trap damage" setting limits trap damage to the hero, and nothing else. "None" includes lingering effects. */
public class TrapDamageTest {

	private Hero hero;
	private final Trap trap = new RockfallTrap();

	private static int defaultMode;

	@BeforeClass
	public static void setUp() {
		LevelGenTest.setUp();
		defaultMode = SPDSettings.trapDamage(); //read before any test changes it
	}

	@Before
	public void newHero() {
		//there is no game scene to interrupt input on
		hero = new Hero() {
			@Override
			public void interrupt() {}
		};
		hero.HP = hero.HT = 20;
		Dungeon.hero = hero;
	}

	@Test
	public void defaultIsNone() {
		assertEquals( TrapDamage.NONE, defaultMode );
	}

	@Test
	public void normalIsUnchanged() {
		SPDSettings.trapDamage( TrapDamage.NORMAL );
		assertEquals( 100, TrapDamage.adjust( 100, hero, trap ) );
	}

	@Test
	public void reducedHalvesAndCannotKill() {
		SPDSettings.trapDamage( TrapDamage.REDUCED );
		assertEquals( 5, TrapDamage.adjust( 10, hero, trap ) );
		assertEquals( 1, TrapDamage.adjust( 1, hero, trap ) );
		assertEquals( 0, TrapDamage.adjust( 0, hero, trap ) );
		assertEquals( 19, TrapDamage.adjust( 100, hero, trap ) );

		//shields may absorb damage
		Buff.affect( hero, Barrier.class ).setShield( 5 );
		assertEquals( 24, TrapDamage.adjust( 100, hero, trap ) );

		hero.damage( 100, trap );
		assertEquals( 1, hero.HP );
		assertEquals( 0, hero.shielding() );
		hero.damage( 100, trap );
		assertEquals( 1, hero.HP );
		assertTrue( hero.isAlive() );
	}

	@Test
	public void noneDealsNothing() {
		SPDSettings.trapDamage( TrapDamage.NONE );
		assertEquals( 0, TrapDamage.adjust( 100, hero, trap ) );
		hero.damage( 100, trap );
		assertEquals( 20, hero.HP );
	}

	@Test
	public void explosiveTrapBombCounts() {
		SPDSettings.trapDamage( TrapDamage.NONE );
		Bomb bomb = new Bomb();
		assertEquals( 10, TrapDamage.adjust( 10, hero, bomb ) );
		bomb.fromTrap = true;
		assertEquals( 0, TrapDamage.adjust( 10, hero, bomb ) );
	}

	@Test
	public void otherDamageDuringATrapHitCounts() {
		SPDSettings.trapDamage( TrapDamage.NONE );
		TrapDamage.runAsTrapHit( () -> hero.damage( 10, new Object() ) );
		assertEquals( 20, hero.HP );
		assertEquals( 10, TrapDamage.adjust( 10, hero, new Object() ) );
	}

	@Test
	public void otherSourcesAndTargetsAreUntouched() {
		Char rat = new Rat();
		for (int mode : new int[]{ TrapDamage.NORMAL, TrapDamage.REDUCED, TrapDamage.NONE }) {
			SPDSettings.trapDamage( mode );
			assertEquals( 100, TrapDamage.adjust( 100, hero, new Object() ) );
			assertEquals( 100, TrapDamage.adjust( 100, rat, trap ) );
		}
	}

	// *** lingering effects ***

	private Rat rat;
	private int cell;

	//puts the hero (and a tough rat, 2 cells to the right) in an empty 9x9 area, with no other actors around
	private void enterLevel( int terrain ) {
		SPDSettings.modifiers( new Modifiers() );
		Dungeon.daily = Dungeon.dailyReplay = false;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.seed = 1;
		Dungeon.init();
		Dungeon.depth = 7;
		Dungeon.branch = 0;
		Level level = Dungeon.newLevel();
		Dungeon.level = level;
		newHero();
		hero.HP = hero.HT = 1000;

		Actor.clear();
		level.mobs.clear();
		level.blobs.clear();
		level.heaps.clear();
		level.plants.clear();
		level.traps.clear();
		for (int i = 0; i < level.length(); i++) level.map[i] = Terrain.WALL;
		cell = level.width() * (level.height() / 2) + level.width() / 2;
		for (int y = -4; y <= 4; y++) {
			for (int x = -4; x <= 4; x++) level.map[cell + x + y * level.width()] = terrain;
		}
		level.buildFlagMaps();
		PathFinder.setMapSize( level.width(), level.height() );
		level.heroFOV = new boolean[level.length()];

		hero.pos = cell;
		Actor.add( hero );
		rat = new Rat();
		rat.HP = rat.HT = 1000;
		rat.pos = cell + 2;
		Actor.add( rat );
	}

	private void activate( Trap trap ) {
		trap.set( cell ).activateAsTrap();
	}

	//blobs, and the debuffs they apply
	private void turns( int n ) {
		for (int i = 0; i < n; i++) {
			for (Blob blob : Dungeon.level.blobs.values().toArray( new Blob[0] )) blob.act();
			for (Char ch : new Char[]{ hero, rat }) {
				for (Buff buff : ch.buffs().toArray( new Buff[0] )) {
					if (buff instanceof Buff.DOTbuff && ch.buffs().contains( buff )) buff.act();
				}
			}
		}
	}

	//like BurningTrap, without particles as there is no scene to add them to
	public static class FireTrap extends Trap {
		@Override
		public void activate() {
			for (int i : PathFinder.NEIGHBOURS9) Blob.seed( pos + i, 2, Fire.class );
		}
	}

	private static final Class<?>[] LINGERING = {
			ToxicTrap.class, CorrosionTrap.class, FireTrap.class, ShockingTrap.class, StormTrap.class,
			OozeTrap.class, FlashingTrap.class
	};

	@Test
	public void noneStopsLingeringDamage() throws Exception {
		for (Class<?> cls : LINGERING) {
			enterLevel( Terrain.EMPTY );
			SPDSettings.trapDamage( TrapDamage.NONE );
			activate( (Trap) cls.newInstance() );
			turns( 15 );
			assertEquals( cls.getSimpleName(), 1000, hero.HP );
			for (Class<? extends Buff> buff : java.util.Arrays.asList(
					Burning.class, Poison.class, Corrosion.class, Ooze.class, Bleeding.class)) {
				assertNull( cls.getSimpleName(), hero.buff( buff ) );
			}
		}
	}

	@Test
	public void otherModesKeepLingeringDamage() throws Exception {
		for (int mode : new int[]{ TrapDamage.NORMAL, TrapDamage.REDUCED }) {
			for (Class<?> cls : LINGERING) {
				enterLevel( Terrain.EMPTY );
				SPDSettings.trapDamage( mode );
				activate( (Trap) cls.newInstance() );
				if (cls == FlashingTrap.class) { //bleeding can't act without a sprite
					assertNotNull( hero.buff( Bleeding.class ) );
					continue;
				}
				turns( 15 );
				assertTrue( cls.getSimpleName(), hero.HP < 1000 );
			}
		}
	}

	@Test
	public void harmlessDebuffsStay() {
		enterLevel( Terrain.EMPTY );
		SPDSettings.trapDamage( TrapDamage.NONE );
		activate( new FlashingTrap() );
		activate( new StormTrap() );
		turns( 1 );
		assertNotNull( hero.buff( Cripple.class ) );
		assertNotNull( hero.buff( Paralysis.class ) );
	}

	@Test
	public void gasStillHurtsMobs() {
		enterLevel( Terrain.EMPTY );
		SPDSettings.trapDamage( TrapDamage.NONE );
		activate( new ToxicTrap() );
		turns( 10 );
		assertEquals( 1000, hero.HP );
		assertTrue( rat.HP < 1000 );
	}

	@Test
	public void blobsFromOtherSourcesStillHurt() {
		for (Class<? extends Blob> cls : java.util.Arrays.asList(
				ToxicGas.class, Fire.class, Electricity.class, CorrosiveGas.class)) {
			enterLevel( Terrain.EMPTY );
			SPDSettings.trapDamage( TrapDamage.NONE );
			Blob blob = Blob.seed( cell, 100, cls );
			if (blob instanceof CorrosiveGas) ((CorrosiveGas) blob).setStrength( 3 );
			turns( 10 );
			assertTrue( cls.getSimpleName(), hero.HP < 1000 );
		}
	}

	@Test
	public void otherGasInTheSameBlobStillHurts() {
		//trap gas far from the hero, on the same level as gas from something else
		enterLevel( Terrain.EMPTY );
		SPDSettings.trapDamage( TrapDamage.NONE );
		new ToxicTrap().set( cell - 4 - 4*Dungeon.level.width() ).activateAsTrap();
		Blob.seed( cell, 1000, ToxicGas.class );
		turns( 3 );
		assertTrue( hero.HP < 1000 );

		//a lot of other gas thrown into a little trap gas
		enterLevel( Terrain.EMPTY );
		TrapDamage.runAsAftermath( () -> Blob.seed( cell, 20, ToxicGas.class ) );
		Blob.seed( cell, 1000, ToxicGas.class );
		turns( 3 );
		assertTrue( hero.HP < 1000 );
	}

	@Test
	public void trapElectricityThroughWaterIsHarmless() {
		enterLevel( Terrain.WATER );
		SPDSettings.trapDamage( TrapDamage.NONE );
		new StormTrap().set( cell + 4 ).activateAsTrap();
		turns( 5 );
		assertNotNull( hero.buff( Paralysis.class ) );
		assertEquals( 1000, hero.HP );
		assertTrue( rat.HP < 1000 );
	}

	@Test
	public void trapFireSpreadingThroughGrassIsHarmless() {
		enterLevel( Terrain.GRASS );
		SPDSettings.trapDamage( TrapDamage.NONE );
		//reaches the hero both by itself and from the burning rat
		new FireTrap().set( cell + 3 ).activateAsTrap();
		boolean reached = false;
		for (int i = 0; i < 15; i++) {
			turns( 1 );
			reached |= Blob.volumeAt( cell, Fire.class ) > 0;
		}
		assertTrue( reached );
		assertEquals( 1000, hero.HP );
		assertTrue( rat.HP < 1000 );
	}

	@Test
	public void existingDebuffsAreKeptButNotExtended() {
		enterLevel( Terrain.EMPTY );
		SPDSettings.trapDamage( TrapDamage.NONE );
		Buff.affect( hero, Poison.class ).set( 3 );
		int before = hero.buff( Poison.class ).totalIncomingDMG();
		TrapDamage.runAsAftermath( () -> Buff.affect( hero, Poison.class ).set( 50 ) );
		assertEquals( before, hero.buff( Poison.class ).totalIncomingDMG() );
		turns( 1 );
		assertTrue( hero.HP < 1000 );
	}

	@Test
	public void trapGasIsRememberedInSaves() {
		enterLevel( Terrain.EMPTY );
		SPDSettings.trapDamage( TrapDamage.NONE );
		activate( new ToxicTrap() );
		turns( 2 );
		Bundle bundle = new Bundle();
		bundle.put( "gas", Dungeon.level.blobs.get( ToxicGas.class ) );
		ToxicGas restored = (ToxicGas) bundle.get( "gas" );
		assertTrue( restored.volume > 0 );
		Dungeon.level.blobs.put( ToxicGas.class, restored );
		turns( 5 );
		assertEquals( 1000, hero.HP );
		assertTrue( rat.HP < 1000 );
	}

	@Test
	public void trapFallsAreRememberedInSaves() {
		for (boolean fromTrap : new boolean[]{ true, false }) {
			TrapDamage.runAsAftermath( fromTrap, () -> {
				Bundle bundle = new Bundle();
				bundle.put( "pit", new PitfallTrap.DelayedPit() );
				Bundle again = new Bundle();
				again.put( "pit", bundle.get( "pit" ) );
				assertEquals( fromTrap, again.getBundle( "pit" ).getBoolean( "from_trap" ) );
			} );
		}
		SPDSettings.trapDamage( TrapDamage.NONE );
		TrapDamage.runAsAftermath( () -> hero.damage( 10, new Chasm() ) );
		assertEquals( 20, hero.HP );
		hero.damage( 5, new Chasm() );
		assertEquals( 15, hero.HP );
		assertFalse( TrapDamage.inTrapEffect() );
	}
}
