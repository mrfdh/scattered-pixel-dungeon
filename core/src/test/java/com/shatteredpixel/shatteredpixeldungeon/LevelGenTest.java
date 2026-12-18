/*
 * Scattered Pixel Dungeon port: headless level generation test (T6.2).
 *
 * For each modifier set (no challenges, each challenge alone with its requirements, the T6.1
 * tier configurations and a few random dynasties) and a few seeds, starts a run and generates
 * every floor of the main path in order, as a real game would. For each floor it checks that
 * generation does not throw, that the level survives a save/load round trip, and that the
 * regular exit can be reached from the entrance.
 *
 * Run: ./gradlew :core:test --tests '*LevelGenTest*'
 * Options (system properties): -Dlevelgen.seeds=N (default 3), -Dlevelgen.only=NAME[,NAME]
 * (configuration names, e.g. none,DARKNESS,tier1), -Dlevelgen.branches=false to skip the
 * quest sub-floors.
 */

package com.shatteredpixel.shatteredpixeldungeon;

import static org.junit.Assert.fail;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.levelpacks.Marker;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;
import com.watabou.utils.PathFinder;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class LevelGenTest {

	private static HeadlessApplication app;

	private static final int HANG_SECONDS = Integer.getInteger( "levelgen.hangSeconds", 60 );
	private static final ExecutorService worker = Executors.newSingleThreadExecutor( r -> {
		Thread t = new Thread( r, "levelgen" );
		t.setDaemon( true );
		return t;
	} );
	private static Thread workerThread;
	private static List<String> hungStack = new ArrayList<>();

	private static class AbortSweep extends RuntimeException {}

	/** Runs a generation step on the worker thread; a step that never returns is reported, not waited on forever. */
	private static <T> T withTimeout( Callable<T> step ) throws Throwable {
		Future<T> future = worker.submit( () -> {
			workerThread = Thread.currentThread();
			return step.call();
		} );
		try {
			return future.get( HANG_SECONDS, TimeUnit.SECONDS );
		} catch (ExecutionException e) {
			throw e.getCause();
		} catch (TimeoutException e) {
			hungStack = new ArrayList<>();
			for (StackTraceElement el : workerThread.getStackTrace()) {
				if (hungStack.size() < 10) hungStack.add( "at " + el );
			}
			throw e;
		}
	}

	@BeforeClass
	public static void setUp() {
		HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
		config.updatesPerSecond = -1; //no render loop
		app = new HeadlessApplication( new ApplicationAdapter() {}, config );

		//keep settings in memory: never touch the real game's settings.xml
		GameSettings.set( new MemoryPreferences() );
		//badges, journal and save files go to a scratch folder under core/build/
		java.io.File scratch = new java.io.File( "build/levelgen-files" );
		scratch.mkdirs();
		FileUtils.setDefaultFileProperties( Files.FileType.Absolute, scratch.getAbsolutePath() + "/" );

		//debug build, so the DEBUG challenge is available
		Game.version = "2.0.0-test-INDEV";
		Game.versionCode = 932;
		Messages.setup( Languages.ENGLISH );

		//code that checks the current scene (e.g. HolderMimic) needs a game instance; it has no scene here.
		//allocated without running the constructor, which would set up rendering
		try {
			java.lang.reflect.Field f = Class.forName( "sun.misc.Unsafe" ).getDeclaredField( "theUnsafe" );
			f.setAccessible( true );
			Object unsafe = f.get( null );
			Game.instance = (Game) unsafe.getClass().getMethod( "allocateInstance", Class.class )
					.invoke( unsafe, ShatteredPixelDungeon.class );
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException( e );
		}
	}

	@AfterClass
	public static void tearDown() {
		if (app != null) app.exit();
	}

	@Test
	public void generateAllFloors() {
		int seeds = Integer.getInteger( "levelgen.seeds", 3 );
		boolean branches = Boolean.parseBoolean( System.getProperty( "levelgen.branches", "true" ) );
		Set<String> only = new HashSet<>();
		String onlyProp = System.getProperty( "levelgen.only", "" );
		if (!onlyProp.isEmpty()) only.addAll( Arrays.asList( onlyProp.split( "," ) ) );

		Map<String, Modifiers> configs = configurations();
		//-Dlevelgen.ids=1,2,3 tests only that modifier set (named "custom")
		String idsProp = System.getProperty( "levelgen.ids", "" );
		if (!idsProp.isEmpty()) {
			int[] ids = Arrays.stream( idsProp.split( "[, ]+" ) ).mapToInt( Integer::parseInt ).toArray();
			configs.clear();
			configs.put( "custom", ids( ids ) );
		}
		//-Dlevelgen.seed=ABC-DEF-GHI and -Dlevelgen.hero=WARRIOR pin the run
		String seedProp = System.getProperty( "levelgen.seed", "" );
		String heroProp = System.getProperty( "levelgen.hero", "" );
		List<String> failures = new ArrayList<>();
		boolean aborted = false;
		int levels = 0;
		long start = System.currentTimeMillis();

		for (Map.Entry<String, Modifiers> config : configs.entrySet()) {
			if (!only.isEmpty() && !only.contains( config.getKey() )) continue;
			if (aborted) break;
			for (int s = 0; s < seeds && !aborted; s++) {
				long seed = 1_000_003L * (s + 1) + config.getKey().hashCode();
				HeroClass cls = HeroClass.values()[Math.floorMod( s + config.getKey().hashCode(), HeroClass.values().length )];
				long t0 = System.currentTimeMillis();
				int before = failures.size();
				try {
					if (!seedProp.isEmpty()) seed = DungeonSeed.convertFromCode( seedProp );
				if (!heroProp.isEmpty()) cls = HeroClass.valueOf( heroProp );
				levels += runOne( config.getKey(), config.getValue(), Math.floorMod( seed, DungeonSeed.TOTAL_SEEDS ), cls, branches, failures );
				} catch (AbortSweep e) {
					aborted = true;
				}
				System.out.printf( "LEVELGEN %s seed %d: %dms, %d failures%n", config.getKey(), s, System.currentTimeMillis() - t0, failures.size() - before );
			}
		}

		System.out.printf( "LevelGenTest: %d levels generated in %.1fs, %d failures%n",
				levels, (System.currentTimeMillis() - start) / 1000f, failures.size() );
		if (aborted) failures.add( "sweep aborted after a hang, later configurations were not run" );
		if (!failures.isEmpty()) {
			fail( failures.size() + " failures:\n" + String.join( "\n", failures ) );
		}
	}

	/** Generates every floor of one run; returns the number of floors generated. */
	private int runOne( String name, Modifiers modifiers, long seed, HeroClass cls, boolean branches, List<String> failures ) {
		String run = String.format( "[%s seed=%s %s]", name, DungeonSeed.convertToCode( seed ), cls );
		try {
			SPDSettings.modifiers( new Modifiers( modifiers ) );
			Dungeon.daily = Dungeon.dailyReplay = false;
			Dungeon.seed = seed;
			GamesInProgress.selectedClass = cls;
			Dungeon.init();
		} catch (Throwable t) {
			failures.add( run + " init: " + trace( t ) );
			return 0;
		}

		int count = 0;
		for (Marker marker : Dungeon.levelPack.markers()) {
			int depth = marker.depth();
			if (!generate( run, depth, 0, failures )) return count;
			count++;
			if (branches) {
				Class<? extends Level> branchClass = Dungeon.levelPack.levelClass( depth, 1 );
				if (branchClass != null && branchClass != DeadEndLevel.class) {
					generate( run, depth, 1, failures );
					count++;
				}
			}
		}
		return count;
	}

	/** Generates one floor and checks it; returns false if the rest of the run should be skipped. */
	private boolean generate( String run, int depth, int branch, List<String> failures ) {
		String where = run + " depth " + depth + (branch != 0 ? "/" + branch : "");
		Level level;
		try {
			Dungeon.depth = depth;
			Dungeon.branch = branch;
			level = withTimeout( Dungeon::newLevel );
			Dungeon.level = level;
		} catch (TimeoutException t) {
			//the generator thread is still stuck in a loop and shares all static state: stop here
			failures.add( where + " generation: HUNG (over " + HANG_SECONDS + "s)\n    " + String.join( "\n    ", hungStack ) );
			throw new AbortSweep();
		} catch (Throwable t) {
			failures.add( where + " generation: " + trace( t ) );
			//later floors would not match a real run, skip them
			return branch != 0;
		}

		try {
			Bundle bundle = new Bundle();
			bundle.put( "level", level );
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			Bundle.write( bundle, out );
			Bundle restored = Bundle.read( new ByteArrayInputStream( out.toByteArray() ) );
			if (!(restored.get( "level" ) instanceof Level)) {
				failures.add( where + " save/load: level did not restore" );
			}
		} catch (Throwable t) {
			failures.add( where + " save/load: " + trace( t ) );
		}

		//restoring builds a second level; the generated one stays current
		Dungeon.level = level;

		//boss arenas change layout during the fight, their exits are closed at first
		String unconnected = branch == 0 && Dungeon.bossLevel( depth ) ? null : checkConnected( level );
		if (unconnected != null) failures.add( where + " " + level.getClass().getSimpleName() + ": " + unconnected );
		return true;
	}

	/** @return null if the regular exit is reachable from the entrance, else a description */
	private static String checkConnected( Level level ) {
		//mining levels are dug through, the walls are the point
		if (level instanceof MiningLevel) return null;

		LevelTransition entrance = level.getTransition( null );
		LevelTransition exit = level.getTransition( LevelTransition.Type.REGULAR_EXIT );
		if (entrance == null) return "no entrance";
		if (exit == null || exit == entrance) return null;

		boolean[] walkable = new boolean[level.length()];
		for (int i = 0; i < walkable.length; i++) {
			int t = level.map[i];
			walkable[i] = level.passable[i]
					|| (Terrain.flags[t] & Terrain.SECRET) != 0
					|| t == Terrain.DOOR || t == Terrain.OPEN_DOOR || t == Terrain.LOCKED_DOOR
					|| t == Terrain.HERO_LKD_DR || t == Terrain.CRYSTAL_DOOR || t == Terrain.BARRICADE
					//visible traps (terrain, or TCPD overlay traps on grass/water/...) are not in passable, but walkable
					|| t == Terrain.TRAP || t == Terrain.INACTIVE_TRAP || level.traps.get( i ) != null
					|| t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT
					|| t == Terrain.EXIT || t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP;
		}
		PathFinder.setMapSize( level.width(), level.height() );
		PathFinder.buildDistanceMap( entrance.cell(), walkable );
		//any cell of the exit area counts
		for (int x = exit.left; x <= exit.right; x++) {
			for (int y = exit.top; y <= exit.bottom; y++) {
				if (PathFinder.distance[x + y * level.width()] != Integer.MAX_VALUE) return null;
			}
		}
		if (Boolean.getBoolean( "levelgen.dump" )) {
			//E entrance, X exit, '.' reached, '#' wall, digits/letters: unreached terrain id (base 36)
			StringBuilder map = new StringBuilder( "\n" );
			for (int y = 0; y < level.height(); y++) {
				for (int x = 0; x < level.width(); x++) {
					int i = x + y * level.width();
					char ch;
					if (i == entrance.cell()) ch = 'E';
					else if (exit.inside( i )) ch = 'X';
					else if (PathFinder.distance[i] != Integer.MAX_VALUE) ch = '.';
					else if (level.map[i] == Terrain.WALL || level.map[i] == Terrain.WALL_DECO) ch = '#';
					else ch = Character.forDigit( level.map[i] % 36, 36 );
					map.append( ch );
				}
				map.append( '\n' );
			}
			System.out.println( map );
		}
		return "exit " + exit.cell() + " not reachable from entrance " + entrance.cell();
	}

	/** Modifier sets to test, by name. */
	private static Map<String, Modifiers> configurations() {
		Map<String, Modifiers> result = new LinkedHashMap<>();
		result.put( "none", new Modifiers() );

		for (Challenges c : Challenges.values()) {
			if (c.deprecated()) continue;
			Modifiers m = new Modifiers();
			m.set( c, true );
			for (Challenges req : m.recursiveRequirements( c )) m.set( req, true );
			result.put( c.name(), m );
		}

		//the T6.1 smoke matrix configurations (docs/tcpd-port/qa/T6.1-smoke.md)
		int[] tier1 = { 0, 1, 2, 3, 4, 5, 6, 19, 56, 90, 7, 8, 9, 10, 11, 12, 14, 15, 16, 17, 18, 20, 32, 39, 41, 45, 63, 66, 68, 71, 75, 76, 86, 94, 96, 101 };
		int[] tier2 = { 21, 22, 23, 25, 26, 27, 28, 29, 30, 33, 40, 42, 43, 44, 46, 48, 49, 50, 57, 59, 60, 61, 64, 67, 69, 70, 72, 77, 84, 87, 89, 93, 97, 98, 100 };
		int[] tier3 = { 24, 31, 34, 35, 36, 47, 51, 58, 62, 65, 74, 85 };
		int[] tier4 = { 73, 92 };
		int[] tier5 = { 13, 37, 38, 53, 54, 52, 80, 103, 95, 91, 102, 40, 78, 79, 90, 81, 88, 87, 86, 83 };
		result.put( "upstream9", ids( new int[]{ 0, 1, 2, 3, 4, 5, 6, 19, 56, 90 } ) );
		result.put( "tier1", ids( tier1 ) );
		result.put( "tier12", ids( tier1, tier2 ) );
		result.put( "tier123", ids( tier1, tier2, tier3 ) );
		result.put( "tier1234", ids( tier1, tier2, tier3, tier4 ) );
		result.put( "tier5", ids( tier5 ) );
		//player report: GRINDING with all three level size modifiers froze or crashed on floor 2
		result.put( "grindHuge", ids( new int[]{ 14, 86, 87, 90, 81, 88, 13, 37, 38 } ) );

		for (int i = 1; i <= 3; i++) {
			Modifiers m = new Modifiers();
			m.randomize( 7919L * i );
			result.put( "random" + i, m );
		}
		return result;
	}

	private static Modifiers ids( int[]... groups ) {
		Modifiers m = new Modifiers();
		for (int[] group : groups) {
			for (int id : group) m.set( Challenges.fromId( id ), true );
		}
		return m;
	}

	private static String trace( Throwable t ) {
		StringWriter w = new StringWriter();
		t.printStackTrace( new PrintWriter( w ) );
		String[] lines = w.toString().split( "\n" );
		//the first few frames are enough to find the cause
		return String.join( "\n    ", Arrays.copyOf( lines, Math.min( lines.length, 12 ) ) );
	}

	/** In-memory settings, so the test never reads or writes the player's settings.xml. */
	private static class MemoryPreferences implements Preferences {
		private final Map<String, Object> values = new HashMap<>();

		public Preferences putBoolean( String key, boolean val ) { values.put( key, val ); return this; }
		public Preferences putInteger( String key, int val ) { values.put( key, val ); return this; }
		public Preferences putLong( String key, long val ) { values.put( key, val ); return this; }
		public Preferences putFloat( String key, float val ) { values.put( key, val ); return this; }
		public Preferences putString( String key, String val ) { values.put( key, val ); return this; }
		public Preferences put( Map<String, ?> vals ) { values.putAll( vals ); return this; }
		public boolean getBoolean( String key ) { return getBoolean( key, false ); }
		public int getInteger( String key ) { return getInteger( key, 0 ); }
		public long getLong( String key ) { return getLong( key, 0 ); }
		public float getFloat( String key ) { return getFloat( key, 0 ); }
		public String getString( String key ) { return getString( key, "" ); }
		public boolean getBoolean( String key, boolean defValue ) { Object v = values.get( key ); return v instanceof Boolean ? (Boolean) v : defValue; }
		public int getInteger( String key, int defValue ) { Object v = values.get( key ); return v instanceof Integer ? (Integer) v : defValue; }
		public long getLong( String key, long defValue ) { Object v = values.get( key ); return v instanceof Long ? (Long) v : defValue; }
		public float getFloat( String key, float defValue ) { Object v = values.get( key ); return v instanceof Float ? (Float) v : defValue; }
		public String getString( String key, String defValue ) { Object v = values.get( key ); return v instanceof String ? (String) v : defValue; }
		public Map<String, ?> get() { return values; }
		public boolean contains( String key ) { return values.containsKey( key ); }
		public void clear() { values.clear(); }
		public void remove( String key ) { values.remove( key ); }
		public void flush() {}
	}
}
