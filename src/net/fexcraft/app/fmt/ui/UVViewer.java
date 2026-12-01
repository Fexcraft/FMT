package net.fexcraft.app.fmt.ui;

import net.fexcraft.app.fmt.FMT;
import net.fexcraft.app.fmt.polygon.uv.Face;
import net.fexcraft.app.fmt.polygon.uv.NoFace;
import net.fexcraft.app.fmt.texture.TextureGroup;
import net.fexcraft.app.fmt.update.UpdateEvent;
import net.fexcraft.app.fmt.update.UpdateHandler;
import net.fexcraft.app.fmt.update.UpdateHandler.UpdateCompound;
import net.fexcraft.lib.common.math.RGB;

import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_0;
import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_1;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class UVViewer extends Frame {

	public static Face SELECTED = NoFace.NONE;
	private UpdateCompound compound = new UpdateCompound();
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
		DropList<TextureGroup> texgroups = new DropList<>(300);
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

		public TextureView(){
			pos(5, 30);
			size(512, 512);
			render_sub_even_if_invisible = true;
		}

		public void set(TextureGroup group){
			texture = group.typeid();
		}

		public void zoom_in(){
			size(w * 2, h * 2);
			recompile();
		}

		public void zoom_out(){
			if(w <= 512) return;
			size(w * 0.5f, h * 0.5f);
			recompile();
		}

		public void toggleBorders(){

		}

	}

}
