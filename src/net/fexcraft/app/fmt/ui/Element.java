package net.fexcraft.app.fmt.ui;

import net.fexcraft.app.fmt.FMT;
import net.fexcraft.app.fmt.polygon.GLObject;
import net.fexcraft.app.fmt.polygon.PolyRenderer;
import net.fexcraft.app.fmt.texture.TextureManager;
import net.fexcraft.app.fmt.utils.GGR;
import net.fexcraft.app.fmt.utils.Translator;
import net.fexcraft.lib.common.math.RGB;
import net.fexcraft.lib.frl.Polygon;
import net.fexcraft.lib.frl.Polyhedron;
import net.fexcraft.lib.frl.Vertex;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static net.fexcraft.app.fmt.polygon.PolyRenderer.DRAW_UI;
import static net.fexcraft.app.fmt.polygon.PolyRenderer.DRAW_UI_LINES;
import static net.fexcraft.app.fmt.settings.Settings.*;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class Element {

	public static Element SELECTED;
	public static Element HOVERED;
	public static double HOVER_TIMER;
	public Polyhedron hedron;
	public Consumer<ClickInfo> onclick;
	public Consumer<ScrollInfo> onscroll;
	public List<Element> elements;
	public Element root;
	public Element hint;
	public String texture;
	public boolean visible;
	public boolean hovered;
	public boolean hoverable;
	public boolean selectable;
	private RGB border;
	public RGB col_def = RGB.WHITE.copy();
	public RGB col_hov = GENERIC_HOVER.value.copy();
	public RGB col_sel = GENERIC_SELECTED.value.copy();
	public Text text;
	private ElmShape shape = ElmShape.RECTANGLE;
	public float[] pickpos = new float[4];
	public CheckMode check_mode = CheckMode.IN_WINDOW;
	public boolean render_sub_even_if_invisible = false;
	public boolean update_if_invisible = false;
	private float x;
	private float y;
	public float zoff;
	public float w;
	public float h;

	public Element(){
		hedron = new Polyhedron();
		visible = true;
	}

	public void init(Object... args){

	}

	public Element rRecompile(){
		recompile();
		if(elements == null) return this;
		for(Element elm : elements) elm.rRecompile();
		return this;
	}

	public Element recompile(){
		hedron.recompile = true;
		hedron.polygons.clear();
		hedron.glObj(GLObject.class).textured = texture != null;
		updatePickPosX();
		updatePickPosY();
		float z = z();
		switch(shape){
			case RECTANGLE -> {
				hedron.polygons.add(new Polygon(new Vertex[]{
					new Vertex(w, 0, z).uv(1, 0),
					new Vertex(0, 0, z).uv(0, 0),
					new Vertex(0, h, z).uv(0, 1),
					new Vertex(w, h, z).uv(1, 1)
				}));
			}
			case RECT_ROUNDED -> {
				hedron.polygons.add(new Polygon(new Vertex[]{
					new Vertex(5, 0, z),
					new Vertex(0, 5, z),
					new Vertex(0, h - 5, z),
					new Vertex(5, h, z),
					new Vertex(w - 5, h, z),
					new Vertex(w, h - 5, z),
					new Vertex(w, 5, z),
					new Vertex(w - 5, 0, z)
				}));
			}
			case CUSTOM -> {
				genShape();
			}
			case NONE -> {}
		}
		if(text != null) text.recompile();
		if(hint != null) hint.recompile();
		return this;
	}

	protected void genShape(){}

	public float x(){
		return x;
	}

	public float y(){
		return y;
	}

	public float gx(){
		return root == null ? x : root.gx() + x;
	}

	public float gy(){
		return root == null ? y : root.gy() + y;
	}

	public void x(float nx){
		x = nx;
		updatePickPosX();
		if(text != null) postext();
		if(elements != null) for(Element elm : elements) elm.xa(0);
	}

	public void y(float ny){
		y = ny;
		updatePickPosY();
		if(text != null) postext();
		if(elements != null) for(Element elm : elements) elm.ya(0);
	}

	public void xa(float nx){
		x += nx;
		updatePickPosX();
		if(text != null) postext();
		if(elements != null) for(Element elm : elements) elm.xa(0);
	}

	public void ya(float ny){
		y += ny;
		updatePickPosY();
		if(text != null) postext();
		if(elements != null) for(Element elm : elements) elm.ya(0);
	}

	public void updatePickPos(){
		updatePickPosX();
		updatePickPosY();
	}

	public void updatePickPosX(){
		pickpos[0] = hedron.posX = gx();
		pickpos[2] = pickpos[0] + w;
	}

	public void updatePickPosY(){
		pickpos[1] = hedron.posY = gy();
		pickpos[3] = pickpos[1] + h;
	}

	public void delete(){
		hedron.delete();
	}

	public Element pos(float x, float y){
		x(x);
		y(y);
		return this;
	}

	public Element posa(float x, float y){
		xa(x);
		ya(y);
		return this;
	}

	public Element uv(float x, float y){
		hedron.texU = x;
		hedron.texV = y;
		return this;
	}

	public Element texture(String newtex){
		TextureManager.load(newtex, true);
		texture = newtex;
		return this;
	}

	public Element size(float x, float y){
		w = x;
		h = y;
		return this;
	}

	public Element color(int color){
		col_def.packed = color;
		hedron.glObj(GLObject.class).polycolor = col_def.toFloatArray();
		return this;
	}

	public Element color(RGB color){
		col_def.packed = color.packed;
		hedron.glObj(GLObject.class).polycolor = col_def.toFloatArray();
		return this;
	}

	public Element hov_color(RGB color){
		col_hov.packed = color.packed;
		return this;
	}

	public Element sel_color(RGB color){
		col_sel.packed = color.packed;
		return this;
	}

	public Element border(RGB color){
		return border(color == null ? -1 : color.packed);
	}

	public Element border(int color){
		if(color < 0) border = null;
		else if(border == null){
			border = new RGB();
			border.packed = color;
		}
		if(border != null){
			hedron.glObj(GLObject.class).linecolor = border.toFloatArray();
		}
		return this;
	}

	public Element shape(ElmShape nshape){
		shape = nshape;
		return this;
	}

	public Element hoverable(boolean bool){
		hoverable = bool;
		return this;
	}

	public Element onclick(Consumer<ClickInfo> cons){
		onclick = cons;
		return this;
	}

	public Element onscroll(Consumer<ScrollInfo> cons){
		onscroll = cons;
		return this;
	}

	public Element hint(String hinttext){
		if(hint == null){
			hint = new Hint();
			hint.root(this);
			hint.init(hinttext);
			hoverable = true;
		}
		hint.translate(hinttext);
		return this;
	}

	public Element text(Object ntext){
		if(text == null) text = new Text(this);
		text.text(ntext);
		return this;
	}

	public Element translate(String ntext){
		return text(Translator.translate(ntext));
	}

	public Element translate(String ntext, Object... format){
		return text(Translator.format(ntext, format));
	}

	public void postext(){
		text.postext();
	}

	public void text_pos(int x, int y){
		text.x = x;
		text.y = y;
		postext();
	}

	public Element defTextPos(){
		text.x = 5;
		text.y = -2;
		postext();
		return this;
	}

	public Element text_scale(float s){
		if(text == null) return this;
		text.scale = s;
		return this;
	}

	public Element text_centered(boolean bool){
		if(text != null) text.centered(bool);
		return this;
	}

	public Element text_color(int col){
		if(text != null) text.color(col);
		return this;
	}

	public Element text_autoscale(){
		if(text != null) text.autoscale = true;
		return this;
	}

	public Element text_font(FontRenderer.FontType type){
		if(text != null) text.font = type;
		return this;
	}

	public void render(){
		PolyRenderer.ELEMENT = this;
		if(!visible || check_mode_fail()){
			if(render_sub_even_if_invisible) if(elements != null) for(Element elm : elements) elm.render();
			return;
		}
		if(border != null){
			PolyRenderer.mode(DRAW_UI_LINES);
			hedron.render();
			PolyRenderer.mode(DRAW_UI);
		}
		if(texture != null) TextureManager.bind(texture);
		hedron.render();
		if(text != null) text.render();
		if(elements != null) for(Element elm : elements) elm.render();
		if(hint != null && hovered && HOVER_TIMER >= HOVER_HINT_TIME.value){
			float x = GGR.xCursorUI() + hint.w + 5 > FMT.SCALED_WIDTH ? GGR.xCursorUI() - hint.w - 5 : GGR.xCursorUI() + 5;
			float y = GGR.yCursorUI() + hint.h > FMT.SCALED_HEIGHT ? FMT.SCALED_HEIGHT - hint.h - 5 : GGR.yCursorUI() + 5;
			hint.pos(x - hedron.posX, y - hedron.posY).render();
		}
	}

	protected boolean check_mode_fail(){
		return check_mode.fail(this);
	}

	public void update0(){
		if(visible || update_if_invisible){
			update();
			if(elements != null) for(Element elm : elements) elm.update0();
		}
		//hovered(false);
	}

	public void update(){}

	public void resize(){
		onResize();
		if(elements == null) return;
		for(Element elm : elements) elm.resize();
	}

	public void onResize(){}

	public void add(Element elm){
		add(elm, new Object[0]);
	}

	public void add(Element elm, Object... args){
		if(elements == null) elements = new ArrayList<>();
		elements.add(elm.root(this));
		elm.init(args);
		elm.recompile();
	}

	public void add(int idx, Element elm, Object... args){
		if(elements == null) elements = new ArrayList<>();
		elements.add(idx, elm.root(this));
		elm.init(args);
		elm.recompile();
	}

	public Element root(Element elm){
		root = elm;
		zoff++;
		return this;
	}

	public void hovered(boolean bool){
		hovered = bool;
		if(hoverable){
			if(border != null){
				hedron.glObj(GLObject.class).linecolor = bool ? PolyRenderer.SELCOLOR : border.toFloatArray();
			}
			update_polycolor();
		}
	}

	protected void update_polycolor(){
		hedron.glObj(GLObject.class).polycolor = (selected() ? col_sel : hovered ? col_hov : col_def).toFloatArray();
	}

	public boolean hoveredx(){
		if(hovered) return true;
		if(elements != null) for(Element elm : elements) if(elm.hoveredx()) return true;
		return false;
	}

	public Element check_mode(CheckMode mode){
		check_mode = mode;
		return this;
	}

	public void click(int x, int y, int b){
		if(!selected() && !root.selected()) select(null);
		if(onclick != null) onclick.accept(new ClickInfo(x, y, (int)(x - gx()), (int)(y - gy()), b));
		else if(selectable) select(this);
	}

	public void click(ClickInfo info){
		if(!selected() && !root.selected()) select(null);
		if(onclick != null) onclick.accept(info);
		else if(selectable) select(this);
	}

	public void scroll(double x, double y){
		if(onscroll != null) onscroll.accept(new ScrollInfo((int)x, (int)y, (int)(x - gx()), (int)(y - gy())));
		else if(root != null) root.scroll(x, y);
	}

	public void scroll(ScrollInfo info){
		if(onscroll != null) onscroll.accept(info);
	}

	public void onDrag(float xdiff, float ydiff){
		if(root != null) root.onDrag(xdiff, ydiff);
	}

	public boolean selected(){
		return this == SELECTED;
	}

	public static void select(Element elm){
		Element osel = SELECTED;
		SELECTED = elm == osel ? null : elm;
		if(osel != null){
			osel.onDeselect(elm);
			osel.update_polycolor();
		}
		if(SELECTED == null) return;
		SELECTED.onSelect();
		SELECTED.update_polycolor();
	}

	protected void onSelect(){

	}

	protected void onDeselect(Element current){

	}

	public boolean isField(){
		return this instanceof Field;
	}

	public static boolean isSelectedAField(){
		return SELECTED != null && SELECTED.isField();
	}

	public Element hide(){
		visible = false;
		return this;
	}

	public Element show(){
		visible = true;
		return this;
	}

	protected float z(){
		if(root == null) return zoff;
		return root.z() + zoff;
	}

	public Element zi(){
		zoff++;
		return this;
	}

	public Element zi(float f){
		zoff += f;
		return this;
	}

	public void clearElements(boolean del){
		if(elements != null){
			for(Element element : elements){
				element.clearElements(false);
				element.delete();
			}
			elements.clear();
		}
		if(del) delete();
	}

	public Element lastElement(){
		if(elements == null || elements.isEmpty()) return null;
		return elements.get(elements.size() - 1);
	}

	public void toggleVisibility(){
		if(visible) hide();
		else show();
	}

	public Element getElmAt(double x, double y){
		if(!visible || check_mode_fail()){
			if(!render_sub_even_if_invisible || elements == null) return null;
		}
		Element ret;
		if(elements != null){
			for(Element elm : elements){
				ret = elm.getElmAt(x, y);
				if(ret != null) return ret;
			}
		}
		if(isOverElm(x, y)) return this;
		return null;
	}

	public boolean isOverElm(double x, double y){
		return x >= pickpos[0] && x <= pickpos[2] && y >= pickpos[1] && y <= pickpos[3];
	}

	public void remElm(Element elm){
		if(elements == null || elm == null) return;
		elements.remove(elm);
		elm.clearElements(true);
	}

	public void remElmIf(Predicate<Element> pre){
		if(elements == null) return;
		elements.removeIf(elm -> {
			if(pre.test(elm)){
				elm.clearElements(true);
				return true;
			}
			return false;
		});
	}

	public int elms_size(){
		return elements == null ? 0 : elements.size();
	}

	public boolean noElements(){
		return elements == null || elements.size() == 0;
	}

	public boolean anyElements(){
		return elements != null && elements.size() > 0;
	}

	public boolean isContainer(){
		return false;
	}

	public Element root(){
		return root == null ? null : root.isContainer() ? root.root() : root;
	}

	public <R extends Element> R rootC(){
		return root == null ? null : (R)(root.isContainer() ? root.root : root);
	}

	public static record ClickInfo(int cx, int cy, int lx, int ly, int button){}

	public static record ScrollInfo(int sx, int sy, int lx, int ly){}

	public static enum ElmShape {

		RECTANGLE,
		RECT_ROUNDED,
		CUSTOM,
		NONE

	}

	public static class CheckMode {

		public Function<Element, Boolean> func;
		public Function<Element, float[]> array;

		public CheckMode(Function<Element, Boolean> func){
			this.func = func;
		}

		public CheckMode with(Function<Element, float[]> array){
			this.array = array;
			return this;
		}

		public static CheckMode IN_WINDOW =
			new CheckMode(elm -> elm.pickpos[0] > FMT.SCALED_WIDTH || elm.pickpos[1] > FMT.SCALED_HEIGHT || elm.pickpos[2] < 0 || elm.pickpos[3] < 0)
				.with(elm -> new float[]{ 0, 0, FMT.WIDTH, FMT.HEIGHT });
		public static CheckMode IN_ROOT =
			new CheckMode(elm -> {
				if(elm.root.isContainer()){
					return elm.pickpos[0] < elm.root.root.pickpos[0] || elm.pickpos[1] < elm.root.root.pickpos[1] || elm.pickpos[2] > elm.root.root.pickpos[2] || elm.pickpos[3] > elm.root.root.pickpos[3];
				}
				else return elm.pickpos[0] < elm.root.pickpos[0] || elm.pickpos[1] < elm.root.pickpos[1] || elm.pickpos[2] > elm.root.pickpos[2] || elm.pickpos[3] > elm.root.pickpos[3];
			}).with(elm -> elm.root.isContainer() ? elm.root.root.pickpos : elm.root.pickpos);
		public static CheckMode NONE = new CheckMode(e -> false).with(e -> new float[]{ 0, 0, FMT.WIDTH, FMT.HEIGHT });

		public boolean fail(Element elm){
			return func.apply(elm);
		}

		public static CheckMode gen(Element root){
			return new CheckMode(elm -> elm.pickpos[0] < root.pickpos[0] || elm.pickpos[1] < root.pickpos[1]
				|| elm.pickpos[2] > root.pickpos[2] || elm.pickpos[3] > root.pickpos[3])
				.with(elm -> root.pickpos);
		}

	}

}
