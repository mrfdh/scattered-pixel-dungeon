package com.shatteredpixel.shatteredpixeldungeon.debug;

import static org.junit.Assert.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.LevelGenTest;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Every Potion of Debug category must list, name and copy all of its items without throwing. */
public class PotionOfDebugTest {

	@BeforeClass
	public static void setUp() {
		LevelGenTest.setUp();
	}

	@Test
	public void categoriesListAndCopy() {
		List<String> failures = new ArrayList<>();
		PotionOfDebug potion = new PotionOfDebug();
		for (PotionOfDebug.ItemsCategory category : potion.categories()) {
			try {
				category.listItems();
			} catch (Throwable t) {
				failures.add( category.name + " listItems: " + t );
			}
			for (PotionOfDebug.ItemClass item : category.items) {
				try {
					item.item().image();
					if (item.copy() == null) failures.add( category.name + " copy null" );
				} catch (Throwable t) {
					failures.add( category.name + " item: " + t );
				}
			}
		}
		assertTrue( String.join( "\n", failures ), failures.isEmpty() );
	}
}
