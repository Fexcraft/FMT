package net.fexcraft.app.fmt.ui;

import net.fexcraft.app.fmt.FMT;
import net.fexcraft.app.fmt.polygon.Group;
import net.fexcraft.app.fmt.polygon.Polygon;
import net.fexcraft.app.fmt.polygon.uv.Face;
import net.fexcraft.app.fmt.polygon.uv.NoFace;
import net.fexcraft.app.fmt.texture.TextureGroup;
import net.fexcraft.app.fmt.update.UpdateEvent;
import net.fexcraft.app.fmt.update.UpdateHandler;
import net.fexcraft.app.fmt.update.UpdateHandler.UpdateCompound;
import net.fexcraft.lib.common.math.RGB;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_0;
import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_1;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class UVViewer extends Frame {

	public static Face SELECTED = NoFace.NONE;
	private UpdateCompound compound = new UpdateCompound();
	private DropList<TextureGroup> texgroups;
	protected boolean minimized;
	private Element container;
	private TextureView texview;

	public UVViewer(){
		size(800, 600);
		pos((FMT.SCALED_WIDTH - w) * 0.5f, (FMT.SCALED_HEIGHT - h) * 0.5f);
		color(GENERIC_BACKGROUND_0.value);
		border(RGB.BLACK);
	}

	@Override
	public Element show(){
		FMT.UI.setFrameOnTop(this);
		minimize(false);
		texgroups.selectEntry(0);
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
		//
		add((container = new Container()).pos(0, 30).size(w, h - 30));
		container.add((texview = new TextureView()));
		texview.check_mode = new CheckMode(e -> false).with(e -> container.pickpos);
		texgroups = new DropList<>(300);
		texgroups.onchange((key, val) -> texview.set(val));
		container.add(texgroups.pos(5, 2));
		container.add(new Element().hoverable(true).texture("icons/uvviewer/zoom_in")
			.size(28, 28).pos(330, 1).onclick(ci -> texview.zoom_in()));
		container.add(new Element().hoverable(true).texture("icons/uvviewer/zoom_out")
			.size(28, 28).pos(360, 1).onclick(ci -> texview.zoom_out()));
		container.add(new Element().hoverable(true).texture("icons/uvviewer/texture")
			.size(28, 28).pos(400, 1).onclick(ci -> texview.toggleVisibility()));
		container.add(new Element().hoverable(true).texture("icons/uvviewer/borders")
			.size(28, 28).pos(430, 1).onclick(ci -> texview.toggleBorders()));
		//
		compound.add(UpdateEvent.TexGroupAdded.class, e -> {
			texgroups.clear();
			for(TextureGroup tg : FMT.MODEL.getTexGroups()) texgroups.addEntry(tg.name, tg);
			texgroups.selectEntry(0);
			texview.set(texgroups.getSelVal());
		});
		compound.add(UpdateEvent.ModelUnload.class, e -> texview.clearGroups());
		UpdateHandler.register(compound);
	}

	public void minimize(boolean bool){
		minimized = bool;
		if(minimized){
			size(800, 30);
			container.hide();
		}
		else {
			size(800, 600);
			container.show();
		}
		recompile();
	}

	public static class TextureView extends Element {

		private static LinkedHashMap<Group, ArrayList<PolyUVElm>> groups = new LinkedHashMap<>();
		private boolean borders;

		public TextureView(){
			pos(5, 30);
			render_sub_even_if_invisible = true;
			onscroll(si -> {
				if(si.sy() > 0) zoom_in();
				else zoom_out();
			});
		}

		public void set(TextureGroup group){
			clearGroups();
			texture = group.typeid();
			size(group.width, group.height);
			for(Group mg : FMT.MODEL.allgroups()){
				if(mg.texgroup != null && mg.texgroup != group) continue;
				ArrayList<PolyUVElm> list = new ArrayList<>();
				for(Polygon polygon : mg){
					PolyUVElm elm = new PolyUVElm(polygon);
					elm.check_mode = check_mode;
					list.add(elm);
					add(elm);
				}
				groups.put(mg, list);
			}
			recompile();
		}

		private void clearGroups(){
			groups.values().forEach(arr -> arr.forEach(this::remElm));
		}

		public void zoom_in(){
			size(w * 2, h * 2);
			recompile();
			for(ArrayList<PolyUVElm> arr : groups.values()){
				for(PolyUVElm elm : arr){
					elm.pos(elm.x() * 2, elm.y() * 2);
					elm.size(elm.w * 2, elm.h * 2);
					elm.recompile();
				}
			}
		}

		public void zoom_out(){
			size(w * 0.5f, h * 0.5f);
			recompile();
			for(ArrayList<PolyUVElm> arr : groups.values()){
				for(PolyUVElm elm : arr){
					elm.pos(elm.x() * 0.5f, elm.y() * 0.5f);
					elm.size(elm.w * 0.5f, elm.h * 0.5f);
					elm.recompile();
				}
			}
		}

		public void toggleBorders(){
			borders = !borders;
			for(ArrayList<PolyUVElm> arr : groups.values()){
				for(PolyUVElm elm : arr){
					elm.border(borders ? RGB.BLACK : null);
				}
			}
		}

	}

	public static class PolyUVElm extends Element {

		private Polygon poly;

		public PolyUVElm(Polygon polygon){
			poly = polygon;
			pos(poly.textureX * 0.5f, poly.textureY * 0.5f);
			render_sub_even_if_invisible = true;
			visible = false;
		}

	}

	public static class UVElm extends Element {

	}

}
