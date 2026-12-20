package net.fexcraft.app.fmt.ui;

import net.fexcraft.app.fmt.FMT;
import net.fexcraft.app.fmt.polygon.PolyRenderer;
import net.fexcraft.app.fmt.polygon.Polygon;
import net.fexcraft.app.fmt.polygon.uv.Face;
import net.fexcraft.app.fmt.polygon.uv.NoFace;
import net.fexcraft.app.fmt.polygon.uv.UVCoords;
import net.fexcraft.app.fmt.settings.Settings;
import net.fexcraft.app.fmt.texture.TextureGroup;
import net.fexcraft.app.fmt.update.PolyVal;
import net.fexcraft.app.fmt.update.PolyVal.PolygonValue;
import net.fexcraft.app.fmt.update.UpdateEvent;
import net.fexcraft.app.fmt.update.UpdateHandler;
import net.fexcraft.app.fmt.update.UpdateHandler.UpdateCompound;
import net.fexcraft.app.fmt.utils.Logging;
import net.fexcraft.lib.common.math.RGB;
import net.fexcraft.lib.frl.Vertex;

import static net.fexcraft.app.fmt.polygon.PolyRenderer.*;
import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_0;
import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_1;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class UVViewer extends Frame {

	public static final PolygonValue TEX_U = PolygonValue.of(PolyVal.TEX, PolyVal.ValAxe.X);
	public static final PolygonValue TEX_V = PolygonValue.of(PolyVal.TEX, PolyVal.ValAxe.Y);
	public static Face SELECTED = NoFace.NONE;
	private static int fwidth = 1000, fheight = 800;
	private UpdateCompound compound = new UpdateCompound();
	private DropList<TextureGroup> texgroups;
	protected boolean minimized;
	private Element container;
	private Element toolbar;
	private TextureView texview;

	public UVViewer(){
		size(fwidth, fheight);
		pos((FMT.SCALED_WIDTH - w) * 0.5f, (FMT.SCALED_HEIGHT - h) * 0.5f);
		color(GENERIC_BACKGROUND_0.value);
		border(RGB.BLACK);
	}

	@Override
	public Element show(){
		FMT.UI.setFrameOnTop(this);
		minimize(false);
		texgroups.selectEntry(0);
		texview.set(texgroups.getSelVal());
		texview.rRecompile();
		return super.show();
	}

	@Override
	public void init(Object... args){
		add(new Element().size(w - 29, 29).color(GENERIC_BACKGROUND_1.value)
			.onclick(ci -> FMT.UI.setFrameOnTop(this))
			.translate("uvviewer.title").text_autoscale());
		elements.get(0).add(new Element().hoverable(true).texture("icons/component/size")
			.size(28, 28).pos(w - 59, 1).onclick(ci -> minimize(!minimized)));
		elements.get(0).add(new Element().hoverable(true).texture("icons/component/exit")
			.size(28, 28).pos(w - 29, 1).onclick(ci -> hide()));
		//
		add((toolbar = new Container()).pos(0, 30).size(w, 30).color(GENERIC_BACKGROUND_0.value));
		texgroups = new DropList<>(300);
		texgroups.onchange((key, val) -> texview.set(val));
		toolbar.add(texgroups.pos(5, 2));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/zoom_in")
			.size(28, 28).pos(330, 1).onclick(ci -> texview.zoom_in()));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/zoom_out")
			.size(28, 28).pos(360, 1).onclick(ci -> texview.zoom_out()));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/texture")
			.size(28, 28).pos(400, 1).onclick(ci -> texview.background.toggleVisibility()));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/borders")
			.size(28, 28).pos(430, 1).onclick(ci -> texview.borders = !texview.borders));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/filled")
			 .size(28, 28).pos(460, 1).onclick(ci -> texview.filled = !texview.filled));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/sel")
			.size(28, 28).pos(490, 1).onclick(ci -> texview.selo = !texview.selo));
		toolbar.add(new Element().hoverable(true).texture("icons/uvviewer/drag")
			.size(28, 28).pos(520, 1).onclick(ci -> texview.drag = !texview.drag));
		//
		add((container = new Container()).pos(0, 60).size(w, h - 60));
		container.add(texview = new TextureView());
		texview.check_mode = new CheckMode(e -> false).with(e -> container.pickpos);
		texview.pos(5, 5);
		texview.background.check_mode = texview.check_mode;
		//
		compound.add(UpdateEvent.TexGroupAdded.class, e -> {
			texgroups.clear();
			for(TextureGroup tg : FMT.MODEL.getTexGroups()) texgroups.addEntry(tg.name, tg);
			texgroups.selectEntry(0);
			texview.set(texgroups.getSelVal());
		});
		compound.add(UpdateEvent.ModelUnload.class, e -> texview.remElmIf(elm -> elm instanceof UVElm));
		compound.add(UpdateEvent.PolygonAdded.class, e -> {
			if(e.group().model != FMT.MODEL) return;
			texview.addUVElms(e.polygon());
		});
		compound.add(UpdateEvent.PolygonRemoved.class, e -> {
			e.polygon().cuv.forEach((k, v) -> {
				if(v.elm != null) texview.remElm(v.elm);
			});
		});
		compound.add(UpdateEvent.PolygonValueEvent.class, e -> {
			if(e.value().val() != PolyVal.TEX) return;
			e.polygon().cuv.forEach((k, v) -> v.elm.recompile());
		});
		compound.add(UpdateEvent.PolygonSelected.class, e -> {
			//
		});
		UpdateHandler.register(compound);
	}

	public void minimize(boolean bool){
		minimized = bool;
		if(minimized){
			size(fwidth, 30);
			container.hide();
		}
		else {
			size(fwidth, fheight);
			container.show();
		}
		recompile();
	}

	public static class TextureView extends Element {

		private static float tg_w, tg_h;
		private static int zoom = 1;
		private static boolean borders = true;
		private static boolean filled = true;
		private static boolean selo;
		private static boolean drag;
		private Element background;

		public TextureView(){
			//render_sub_even_if_invisible = true;
			onscroll(si -> {
				if(si.sy() > 0) zoom_in();
				else zoom_out();
			});
			border(RGB.BLACK);
		}

		@Override
		public void init(Object... args){
			add(background = new Element(){
				@Override
				public boolean isOverElm(double x, double y){
					return false;
				}
			}.zi(-1));
		}

		public void set(TextureGroup group){
			background.texture = group.typeid();
			size(tg_w = group.width, tg_h = group.height);
			background.size(tg_w, tg_h);
			recompile();
			background.recompile();
		}

		public void zoom_in(){
			zoom++;
			scale();
		}

		public void zoom_out(){
			zoom--;
			if(zoom < 1) zoom = 1;
			scale();
		}

		private void scale(){
			size(tg_w * zoom, tg_h * zoom);
			background.size(tg_w * zoom, tg_h * zoom);
			rRecompile();
		}

		public void addUVElms(Polygon polygon){
			if(polygon.getShape().isBoundingBox() || polygon.getShape().isMarker()) return;
			try{
				for(Face face : polygon.getUVFaces()){
					UVCoords coord = polygon.cuv.get(face);
					coord.elm = new UVElm(coord);
					coord.elm.check_mode = check_mode;
					add(coord.elm);
				}
			}
			catch(Exception e){
				Logging.log("Error on UV view add: " + polygon.group().id + "/" + polygon.name());
			}
		}

		@Override
		public void updatePickPosX(){
			super.updatePickPosX();
			if(pickpos[0] < root.pickpos[0]) pickpos[0] = root.pickpos[0];
			if(pickpos[2] > root.pickpos[2]) pickpos[2] = root.pickpos[2];
		}

		@Override
		public void updatePickPosY(){
			super.updatePickPosY();
			if(pickpos[1] < root.pickpos[1]) pickpos[1] = root.pickpos[1];
			if(pickpos[3] > root.pickpos[3]) pickpos[3] = root.pickpos[3];
		}

		@Override
		public void onDrag(float xdiff, float ydiff){
			if(drag) return;
			xa(xdiff);
			ya(ydiff);
		}

	}

	public static class UVElm extends Element {

		private UVCoords coord;

		public UVElm(UVCoords coord){
			shape(ElmShape.CUSTOM);
			//selectable = true;
			onclick(ci -> FMT.MODEL.select(coord.poly()));
			color(coord.poly().getFaceColor(coord.face().index()));
			hov_color(col_def);
			border(RGB.BLACK);
			this.coord = coord;
		}

		@Override
		protected void genShape(){
			if(coord.poly().glm.polygons.isEmpty()) return;
			if(coord.face().index() >= coord.poly().glm.polygons.size()) return;
			var poly = coord.poly().glm.polygons.get(coord.face().index());
			net.fexcraft.lib.frl.Polygon gon;
			if(coord.face().pre()){
				try{
					float[][] fl = coord.poly().newUV(true, false)[coord.face().index()];
					gon = new net.fexcraft.lib.frl.Polygon(new Vertex[]{
						new Vertex((fl[1][0] + coord.poly().textureX) * TextureView.zoom, (fl[0][1] + coord.poly().textureY) * TextureView.zoom, z()).uv(1, 0),
						new Vertex((fl[0][0] + coord.poly().textureX) * TextureView.zoom, (fl[0][1] + coord.poly().textureY) * TextureView.zoom, z()).uv(0, 0),
						new Vertex((fl[0][0] + coord.poly().textureX) * TextureView.zoom, (fl[1][1] + coord.poly().textureY) * TextureView.zoom, z()).uv(0, 1),
						new Vertex((fl[1][0] + coord.poly().textureX) * TextureView.zoom, (fl[1][1] + coord.poly().textureY) * TextureView.zoom, z()).uv(1, 1)
					});
				}
				catch(Exception e){
					Logging.log("Error on UV view gen: " + coord.poly().group().id + "/" + coord.poly().name() + "/" + coord);
					return;
				}
			}
			else if(poly.vertices.length == 4){
				gon = new net.fexcraft.lib.frl.Polygon(new Vertex[]{
					new Vertex(poly.vertices[0].u * TextureView.tg_w * TextureView.zoom, poly.vertices[0].v * TextureView.tg_h * TextureView.zoom, z()).uv(1, 0),
					new Vertex(poly.vertices[1].u * TextureView.tg_w * TextureView.zoom, poly.vertices[1].v * TextureView.tg_h * TextureView.zoom, z()).uv(0, 0),
					new Vertex(poly.vertices[2].u * TextureView.tg_w * TextureView.zoom, poly.vertices[2].v * TextureView.tg_h * TextureView.zoom, z()).uv(0, 1),
					new Vertex(poly.vertices[3].u * TextureView.tg_w * TextureView.zoom, poly.vertices[3].v * TextureView.tg_h * TextureView.zoom, z()).uv(1, 1)
				});
			}
			else{
				gon = new net.fexcraft.lib.frl.Polygon(new Vertex[]{
					new Vertex(poly.vertices[0].u * TextureView.tg_w * TextureView.zoom, poly.vertices[0].v * TextureView.tg_h * TextureView.zoom, z()).uv(1, 0),
					new Vertex(poly.vertices[1].u * TextureView.tg_w * TextureView.zoom, poly.vertices[1].v * TextureView.tg_h * TextureView.zoom, z()).uv(0, 0),
					new Vertex(poly.vertices[2].u * TextureView.tg_w * TextureView.zoom, poly.vertices[2].v * TextureView.tg_h * TextureView.zoom, z()).uv(0, 1)
				});
			}
			if(((gon.vertices[1].vector.x - gon.vertices[0].vector.x) * (gon.vertices[2].vector.y - gon.vertices[0].vector.y)) - ((gon.vertices[1].vector.y - gon.vertices[0].vector.y) * (gon.vertices[2].vector.x - gon.vertices[0].vector.x)) > 0) gon.flip();
			polyToPickposX(this, gon.vertices);
			polyToPickposY(this, gon.vertices);
			hedron.polygons.add(gon);
		}

		@Override
		public void render(){
			PolyRenderer.ELEMENT = this;
			if(!visible || check_mode_fail()) return;
			if(TextureView.selo && !coord.poly().selected) return;
			if(TextureView.borders){
				PolyRenderer.mode(DRAW_UI_LINES);
				hedron.render();
				PolyRenderer.mode(DRAW_UI);
			}
			if(TextureView.filled){
				hedron.render();
			}
		}

		@Override
		public void onDrag(float xdiff, float ydiff){
			if(!TextureView.drag){
				super.onDrag(xdiff, ydiff);
				return;
			}
			if(xdiff != 0f){
				FMT.MODEL.updateValue(TEX_U, null, xdiff / TextureView.zoom);
			}
			if(ydiff != 0f){
				FMT.MODEL.updateValue(TEX_V, null, ydiff / TextureView.zoom);
			}
		}

		@Override
		public void updatePickPosX(){
			if(hedron.polygons.isEmpty()) return;
			polyToPickposX(this, hedron.polygons.get(0).vertices);
			if(pickpos[0] < root.pickpos[0]) pickpos[0] = root.pickpos[0];
			if(pickpos[2] > root.pickpos[2]) pickpos[2] = root.pickpos[2];
		}

		@Override
		public void updatePickPosY(){
			if(hedron.polygons.isEmpty()) return;
			polyToPickposY(this, hedron.polygons.get(0).vertices);
			if(pickpos[1] < root.pickpos[1]) pickpos[1] = root.pickpos[1];
			if(pickpos[3] > root.pickpos[3]) pickpos[3] = root.pickpos[3];
		}

		@Override
		public boolean isOverElm(double x, double y){
			return super.isOverElm(x, y);
		}

		@Override
		protected void onSelect(){
			border(Settings.SELECTION_LINES.value);
		}

		@Override
		protected void onDeselect(Element current){
			border(RGB.BLACK);
		}

	}

	public static void polyToPickposX(Element elm, Vertex[] vertices){
		elm.hedron.posX = elm.gx();
		float nx = vertices[0].vector.x;
		float xx = vertices[0].vector.x;
		for(int i = 1; i < vertices.length; i++){
			if(vertices[i].vector.x < nx) nx = vertices[i].vector.x;
			if(vertices[i].vector.x > xx) xx = vertices[i].vector.x;
		}
		elm.pickpos[0] = nx + elm.hedron.posX;
		elm.pickpos[2] = xx + elm.hedron.posX;
	}

	public static void polyToPickposY(Element elm, Vertex[] vertices){
		elm.hedron.posY = elm.gy();
		float ny = vertices[0].vector.y;
		float xy = vertices[0].vector.y;
		for(int i = 1; i < vertices.length; i++){
			if(vertices[i].vector.y < ny) ny = vertices[i].vector.y;
			if(vertices[i].vector.y > xy) xy = vertices[i].vector.y;
		}
		elm.pickpos[1] = ny + elm.hedron.posY;
		elm.pickpos[3] = xy + elm.hedron.posY;
	}

}
