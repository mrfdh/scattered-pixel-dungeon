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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Visual;
import com.watabou.noosa.ui.Component;

public class WndInfoItem extends Window {
	
	private static final float GAP	= 2;

	private static final int WIDTH_MIN = 120;
	private static final int WIDTH_MAX = 220;

	//only one WndInfoItem can appear at a time
	private static WndInfoItem INSTANCE;

	//TCPD: long descriptions (e.g. the Scroll of Debug) scroll instead of running off the screen
	private static final int MIN_SCROLL_HEIGHT = 40;
	private RenderedTextBlock info;
	private ScrollPane infoPane;
	private float paneTop, paneHeight;

	public WndInfoItem( Heap heap ) {

		super();

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		INSTANCE = this;

		if (heap.type == Heap.Type.HEAP) {
			fillFields( heap.peek() );

		} else {
			fillFields( heap );

		}
	}
	
	public WndInfoItem( Item item ) {
		super();

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		INSTANCE = this;
		
		fillFields( item );
	}

	@Override
	public void hide() {
		super.hide();
		if (INSTANCE == this){
			INSTANCE = null;
		}
	}

	private void fillFields(Heap heap ) {
		
		IconTitle titlebar = new IconTitle( heap );
		titlebar.color( TITLE_COLOR );
		
		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( heap.info(), 6 );

		layoutFields(titlebar, txtInfo);
	}
	
	private void fillFields( Item item ) {
		
		int color = TITLE_COLOR;
		if (item.levelKnown && item.level() > 0) {
			color = ItemSlot.UPGRADED;
		} else if (item.levelKnown && item.level() < 0) {
			color = ItemSlot.DEGRADED;
		}

		IconTitle titlebar = new IconTitle( item );
		titlebar.color( color );
		
		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( item.info(), 6 );
		
		layoutFields(titlebar, txtInfo);
	}

	private void layoutFields(IconTitle title, RenderedTextBlock info){
		int width = WIDTH_MIN;

		info.maxWidth(width);

		//window can go out of the screen on landscape, so widen it as appropriate
		while (PixelScene.landscape()
				&& info.height() > 100
				&& width < WIDTH_MAX){
			width += 20;
			info.maxWidth(width);
		}

		//leaves some space to add the journal button in WndUseItem. This is messy I know.
		if (this instanceof WndUseItem){
			title.setRect( 0, 0, width-16, 0 );
		} else {
			title.setRect( 0, 0, width, 0 );
		}
		add( title );

		info.setPos(title.left(), title.bottom() + GAP);
		add( info );
		this.info = info;

		resize( width, (int)(info.bottom() + 2) );
	}

	//the scroll pane positions its camera from the window's camera, so it must follow when the
	//window is moved (on desktop, item windows are offset next to the inventory pane)
	@Override
	public void offset( int xOffset, int yOffset ) {
		super.offset( xOffset, yOffset );
		if (infoPane != null) infoPane.setRect( 0, paneTop, width, paneHeight );
	}

	//TCPD: subclasses add buttons below the description and then call resize(width, y).
	//If that is taller than the screen, the description moves into a scroll pane that shrinks
	//by the overflow, and everything laid out below it moves up by the same amount.
	@Override
	public void resize( int w, int h ) {
		int maxHeight = (int)(PixelScene.uiCamera.height * 0.9f) - chrome.marginVer();
		if (info != null && h > maxHeight) {
			if (infoPane == null) {
				paneTop = info.top();
				paneHeight = info.height();
				remove( info );
				Component content = new Component();
				content.add( info );
				info.setPos( 0, 0 );
				content.setSize( w, info.height() + 2 );
				infoPane = new ScrollPane( content );
				add( infoPane );
			}
			float newHeight = Math.max( MIN_SCROLL_HEIGHT, paneHeight - (h - maxHeight) );
			float shift = paneHeight - newHeight;
			if (shift > 0) {
				float paneBottom = paneTop + paneHeight;
				for (Gizmo g : members.toArray( new Gizmo[0] )) {
					if (g == null || g == infoPane || g == chrome || g == shadow) continue;
					if (g instanceof Component) {
						Component c = (Component) g;
						if (c.top() >= paneBottom - 0.5f) c.setPos( c.left(), c.top() - shift );
					} else if (g instanceof Visual) {
						Visual v = (Visual) g;
						if (v.y >= paneBottom - 0.5f) v.y -= shift;
					}
				}
				paneHeight = newHeight;
				h -= Math.round( shift );
			}
		}
		super.resize( w, h );
		//the window has to be in its final place before the scroll pane is laid out
		if (infoPane != null) infoPane.setRect( 0, paneTop, w, paneHeight );
	}
}
