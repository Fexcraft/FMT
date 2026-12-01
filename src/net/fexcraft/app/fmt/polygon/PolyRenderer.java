package net.fexcraft.app.fmt.polygon;

import net.fexcraft.app.fmt.polygon.GLObject.GPUData;
import net.fexcraft.app.fmt.settings.Settings;
import net.fexcraft.app.fmt.ui.Element;
import net.fexcraft.app.fmt.utils.ImageHandler;
import net.fexcraft.app.fmt.utils.ShaderManager;
import net.fexcraft.app.fmt.utils.ShaderManager.Uniform;
import net.fexcraft.lib.common.math.V3D;
import net.fexcraft.lib.common.math.V3F;
import net.fexcraft.lib.frl.*;
import net.fexcraft.lib.frl.Polygon;
import net.fexcraft.mod.uni.IDL;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.TreeMap;

import static net.fexcraft.app.fmt.settings.Settings.TRIANGULATION_L;
import static net.fexcraft.lib.common.math.RGB.toFloatArray;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class PolyRenderer extends Renderer {

	public static DrawMode DRAW_TEXTURED = new DrawMode().textured();
	public static DrawMode DRAW_UNTEXTURED = new DrawMode();
	public static DrawMode DRAW_PICKER = new DrawMode();
	public static DrawMode DRAW_COLOR = new DrawMode().color();
	public static DrawMode DRAW_SEL_LINES = new DrawMode().lines();
	public static DrawMode DRAW_LINES = new DrawMode().lines();
	public static DrawMode DRAW_UI = new DrawMode();
	public static DrawMode DRAW_UI_LINES = new DrawMode().lines();
	//
	public static Element ELEMENT = null;
    private static Pivot PIVOT = null;
	private static Model HELPER = null;
	public static float SCALE0 = 1f;
	public static float SCALE1 = 1f;
    private static Matrix4f matrix0 = new Matrix4f();
	private static Matrix4f matrix1 = new Matrix4f();
	private static DrawMode MODE = DRAW_TEXTURED;
	public static ShaderManager.ShaderProgram program;
	public static TreeMap<Integer, int[]> VERTEX_ORDERS = new TreeMap<>();
	public static final float[] LINECOLOR = { 0, 0, 0, 1}, EMPTY = { 0, 0, 0, 0 }, SELCOLOR = { 1, 1, 0, 1 };
	private static final Vector3f GIF_AXIS = new Vector3f(0, 1, 0);
	private boolean subpoly;
	private GLObject glo;
	//

	@Override
	public void render(Polyhedron poly){
		if(!poly.visible) return;
		int index = MODE.lines ? 1 : 0;
		glo = poly.glObj();
		if(poly.recompile || glo.gpu[0].glid == null){
			compile(poly, glo, glo.gpu[0], false);
			compile(poly, glo, glo.gpu[1], true);
			if(MODE == DRAW_UI_LINES && glo.linecolor == null) return;
			else if(glo.linecolor == null) glo.linecolor = LINECOLOR;
			if(glo.polycolor == null) glo.polycolor = EMPTY;
			if(glo.pickercolor == null) glo.pickercolor = EMPTY;
			poly.recompile = false;
		}
		if(!subpoly){
			if(PIVOT == null && HELPER == null){
				matrix0.identity();
				if(ImageHandler.ROT != null && !MODE.ui()) matrix0.rotate(ImageHandler.ROT, GIF_AXIS);
			}
			else if(HELPER != null){
				HELPER.matrix.get(matrix0).scale(HELPER.scl.x, HELPER.scl.y, HELPER.scl.z);
			}
			else{
				PIVOT.matrix.get(matrix0);
			}
		}
		if(SCALE0 != 1f) matrix0.scale(SCALE0);
		matrix0.translate(poly.posX, poly.posY, poly.posZ);
		if(poly.rotY != 0f) matrix0.rotate((float)Math.toRadians(poly.rotY), axis_y);
		if(poly.rotX != 0f) matrix0.rotate((float)Math.toRadians(poly.rotX), axis_x);
		if(poly.rotZ != 0f) matrix0.rotate((float)Math.toRadians(poly.rotZ), axis_z);
		if(SCALE1 != 1f) matrix0.scale(SCALE1);
		//
		glUniformMatrix4fv(program.getUniform(Uniform.MODEL), false, matrix0.get(new float[16]));
		if(MODE.ui()){
			glUniform4fv(program.getUniform(Uniform.LINE_COLOR), MODE == DRAW_UI_LINES ? glo.linecolor : EMPTY);
			glUniform4fv(program.getUniform(Uniform.POLY_COLOR), glo.polycolor);
			glUniform1f(program.getUniform(Uniform.TEXTURED), glo.textured ? 1 : 0);
			//glUniform1f(program.getUniform(Uniform.TINTED), MODE.ui_tinted() ? 1 : 0);
			glUniform4fv(program.getUniform(Uniform.WITHIN), ELEMENT.check_mode.array.apply(ELEMENT));
		}
		else{
			glUniform4fv(program.getUniform(Uniform.LINE_COLOR), MODE.lines ? MODE == DRAW_SEL_LINES ? SELCOLOR : glo.linecolor : EMPTY);
			glUniform4fv(program.getUniform(Uniform.POLY_COLOR), MODE.picker() ? glo.pickercolor : MODE.color ? glo.polycolor : EMPTY);
			glUniform1f(program.getUniform(Uniform.TEXTURED), MODE.textured ? 1 : 0);
		}
		//
        glEnableVertexAttribArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, glo.gpu[index].glid);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 12, 0);
        if(MODE.gl_draw_mode != GL_LINES){
    		glEnableVertexAttribArray(1);
    		glBindBuffer(GL_ARRAY_BUFFER, glo.gpu[index].colorss);
    		glVertexAttribPointer(1, 4, GL_FLOAT, false, 16, 0);
    		glEnableVertexAttribArray(2);
    		glBindBuffer(GL_ARRAY_BUFFER, glo.gpu[index].uvss);
    		glVertexAttribPointer(2, 2, GL_FLOAT, false, 8, 0);
			if(!MODE.ui()){
				glEnableVertexAttribArray(3);
				glBindBuffer(GL_ARRAY_BUFFER, glo.gpu[index].normss);
				glVertexAttribPointer(3, 3, GL_FLOAT, false, 12, 0);
				glEnableVertexAttribArray(4);
				glBindBuffer(GL_ARRAY_BUFFER, glo.gpu[index].lightss);
				glVertexAttribPointer(4, 1, GL_FLOAT, false, 4, 0);
			}
        }
		glDrawArrays(MODE.gl_draw_mode, 0, glo.gpu[index].size);
		//
        if(poly.sub != null){
			subpoly = true;
			matrix1.set(matrix0);
            for(Polyhedron sub : poly.sub){
				matrix0.set(matrix1);
				sub.render();
			}
			subpoly = false;
        }
	}

	public static void setHelper(Model model){
		HELPER = model;
		if(HELPER == null) return;
		Matrix4f matrix = HELPER.matrix = new Matrix4f().identity();
		if(ImageHandler.ROT != null && !MODE.ui()) matrix.rotate(ImageHandler.ROT, GIF_AXIS);
		matrix.translate(HELPER.pos);
		if(HELPER.rot.y != 0f) matrix.rotate((float)Math.toRadians(HELPER.rot.y), axis_y);
		if(HELPER.rot.x != 0f) matrix.rotate((float)Math.toRadians(HELPER.rot.x), axis_x);
		if(HELPER.rot.z != 0f) matrix.rotate((float)Math.toRadians(HELPER.rot.z), axis_z);
	}

	public static void setPivot(Pivot npivot){
		PIVOT = npivot;
		if(PIVOT == null) return;
		Matrix4f matrix = PIVOT.matrix.identity();
		if(ImageHandler.ROT != null && !MODE.ui()) matrix.rotate(ImageHandler.ROT, GIF_AXIS);
		if(PIVOT.root_rot){
			for(Pivot pivot : PIVOT.roots){
				matrix.translate(pivot.pos);
				if(pivot.rot.y != 0f) matrix.rotate((float)Math.toRadians(pivot.rot.y), axis_y);
				if(pivot.rot.x != 0f) matrix.rotate((float)Math.toRadians(pivot.rot.x), axis_x);
				if(pivot.rot.z != 0f) matrix.rotate((float)Math.toRadians(pivot.rot.z), axis_z);
			}
			matrix.translate(PIVOT.pos);
		}
		else{
			V3D trs = PIVOT.getVec(V3D.NULL);
			matrix.translate((float)trs.x, (float)trs.y, (float)trs.z);
		}
		if(PIVOT.rot.y != 0f) matrix.rotate((float)Math.toRadians(PIVOT.rot.y), axis_y);
		if(PIVOT.rot.x != 0f) matrix.rotate((float)Math.toRadians(PIVOT.rot.x), axis_x);
		if(PIVOT.rot.z != 0f) matrix.rotate((float)Math.toRadians(PIVOT.rot.z), axis_z);
	}

	public static void setLightOn(boolean bool){
		glUniform1f(program.getUniform(Uniform.LIGHTING), bool ? 1 : 0);
	}
	
	public static void updateLightState(){
		glUniform1f(program.getUniform(Uniform.LIGHTING), Settings.LIGHTING_ON.value && MODE.lighting ? 1 : 0);
		glUniform3fv(program.getUniform(Uniform.LIGHTCOLOR), Settings.LIGHT_COLOR.value.toFloatArray());
		glUniform3fv(program.getUniform(Uniform.LIGHTPOS), new float[]{ Settings.LIGHT_POSX.value, Settings.LIGHT_POSY.value, Settings.LIGHT_POSZ.value });
		glUniform1f(program.getUniform(Uniform.AMBIENT), Settings.LIGHT_AMBIENT.value);
		glUniform1f(program.getUniform(Uniform.DIFFUSE), Settings.LIGHT_DIFFUSE.value);
	}
    
    public static final Vector3f axis_x = new Vector3f(1, 0, 0);
    public static final Vector3f axis_y = new Vector3f(0, 1, 0);
    public static final Vector3f axis_z = new Vector3f(0, 0, 1);

    private static final int[] orderql = { 0, 1, 0, 3, 2, 1, 2, 3  };
    private static final int[] orderqn = { 0, 1, 2, 3, 0, 2 };
    private static final int[] ordertn = { 0, 1, 2 };
    private static final int[] ordertl = { 0, 1, 0, 2, 1, 2 };

	private void compile(Polyhedron poli, GLObject glo, GPUData obj, boolean lines){
    	for(net.fexcraft.lib.frl.Polygon polygon : poli.polygons){
			if(polygon.vertices.length <= 4){
				obj.size += polygon.vertices.length == 4 ? lines ? 8 : 6 : lines ? 6 : 3;
			}
    		else{
				if(lines) obj.size += polygon.vertices.length * 2;
				else obj.size += (polygon.vertices.length - 2) * 3;
			}
    	}
    	obj. verts = new float[obj.size * 3];
    	if(!lines){
        	obj.   uvs = new float[obj.size * 2];
        	obj. norms = new float[obj.size * 3];
        	obj.colors = new float[obj.size * 4];
        	obj.lights = new float[obj.size];
    	}
		//
    	float[] colarr;
		int ver = 0, uv = 0, nor = 0, lig = 0, col = 0;
    	for(int i = 0; i < poli.polygons.size(); i++){
    		Polygon poly = poli.polygons.get(i);
    		int[] order = poly.vertices.length == 4 ? lines && !TRIANGULATION_L.value ? orderql : orderqn : poly.vertices.length == 3 ? lines ? ordertl : ordertn : genOrder(poly.vertices.length, lines);
        	V3F vec0 = new V3F(poly.vertices[1].vector.sub(poly.vertices[0].vector));
	        V3F vec1 = new V3F(poly.vertices[1].vector.sub(poly.vertices[2].vector));
	        V3F vec2 = vec1.cross(vec0);
			vec2.normalize(vec2);
    		for(int o = 0; o < order.length; o++){
    			Vertex vert = poly.vertices[order[o]];
    			obj.verts[ver++] = vert.vector.x;
    			obj.verts[ver++] = vert.vector.y;
    			obj.verts[ver++] = vert.vector.z;
    			if(lines) continue;
    			obj.uvs[uv++] = vert.u;
    			obj.uvs[uv++] = vert.v;
    			obj.norms[nor++] = vec2.x;
    			obj.norms[nor++] = vec2.y;
    			obj.norms[nor++] = vec2.z;
    			if(glo.polygon == null){
    				if(vert instanceof ColoredVertex){
            			obj.colors[col++] = vert.color().x;
            			obj.colors[col++] = vert.color().y;
            			obj.colors[col++] = vert.color().z;
            			obj.colors[col++] = 1f;
    				}
    				else{
            			obj.colors[col++] = EMPTY[0];
            			obj.colors[col++] = EMPTY[1];
            			obj.colors[col++] = EMPTY[2];
            			obj.colors[col++] = EMPTY[3];
    				}
    			}
    			else{
        			colarr = toFloatArray(glo.polygon.getFaceColor(i));
        			obj.colors[col++] = colarr[0];
        			obj.colors[col++] = colarr[1];
        			obj.colors[col++] = colarr[2];
        			obj.colors[col++] = colarr[3];
    			}
    			obj.lights[lig++] = 1;
    		}
        }
    	/*if(obj.glid != null){
    		glDeleteBuffers(obj.glid);
    		if(!lines){
        		glDeleteBuffers(obj.uvss);
        		glDeleteBuffers(obj.normss);
        		glDeleteBuffers(obj.colorss);
        		glDeleteBuffers(obj.lightss);
    		}
    	}*/
		if(obj.glid == null){
			obj.glid = glGenBuffers();
			if(!lines){
				obj.uvss = glGenBuffers();
				obj.normss = glGenBuffers();
				obj.colorss = glGenBuffers();
				obj.lightss = glGenBuffers();
			}
		}
		//
		glBindBuffer(GL_ARRAY_BUFFER, obj.glid);
		glBufferData(GL_ARRAY_BUFFER, obj.verts, GL_STATIC_DRAW);
		if(lines) return;
		glBindBuffer(GL_ARRAY_BUFFER, obj.uvss);
		glBufferData(GL_ARRAY_BUFFER, obj.uvs, GL_STATIC_DRAW);
		glBindBuffer(GL_ARRAY_BUFFER, obj.normss);
		glBufferData(GL_ARRAY_BUFFER, obj.norms, GL_STATIC_DRAW);
		glBindBuffer(GL_ARRAY_BUFFER, obj.colorss);
		glBufferData(GL_ARRAY_BUFFER, obj.colors, GL_STATIC_DRAW);
		glBindBuffer(GL_ARRAY_BUFFER, obj.lightss);
		glBufferData(GL_ARRAY_BUFFER, obj.lights, GL_STATIC_DRAW);
	}

	private int[] genOrder(int length, boolean lines){
		if(VERTEX_ORDERS.containsKey(lines ? -length : length)) return VERTEX_ORDERS.get(lines ? -length : length);
		int[] order = new int[lines ? length * 2 : (length - 2) * 3];
		int j = 0;
		if(lines){
			for(int i = 0; i < length - 1; i++){
				order[j++] = i;
				order[j++] = i + 1;
			}
			order[j++] = length - 1;
			order[j] = 0;
		}
		else{
			for(int i = 2; i < length; i++){
				order[j++] = 0;
				order[j++] = i - 1;
				order[j++] = i;
			}
		}
		VERTEX_ORDERS.put(lines ? -length : length, order);
		return order;
	}

	@Override
	public void delete(Polyhedron poly){
		GLObject glo = poly.glObj();
		for(int i = 0; i < 2; i++){
    		if(glo.gpu[i].glid != null) glDeleteBuffers(glo.gpu[i].glid);
    		if(i == 0){
        		glDeleteBuffers(glo.gpu[i].uvss);
        		glDeleteBuffers(glo.gpu[i].normss);
        		glDeleteBuffers(glo.gpu[i].colorss);
        		glDeleteBuffers(glo.gpu[i].lightss);
    		}
		}
	}

	@Override
	public void push(){

	}

	@Override
	public void pop(){

	}

	@Override
	public void translate(float x, float y, float z){

	}

	@Override
	public void translate(double x, double y, double z){

	}

	@Override
	public void rotate(float deg, int x, int y, int z){

	}

	@Override
	public void rotate(double deg, int x, int y, int z){

	}

	@Override
	public void rotateRad(float rad, int x, int y, int z){

	}

	@Override
	public void rotateRad(double rad, int x, int y, int z){

	}

	@Override
	public void scale(double x, double y, double z){

	}

	@Override
	public void bind(IDL tex){

	}

	@Override
	public void color(int rgb){

	}

	@Override
	public void light(V3D pos){

	}

	public static class DrawMode {

		public boolean textured;
		public boolean lighting = true;
		public boolean lines;
		public boolean color;
		public int gl_draw_mode = GL_TRIANGLES;

		public DrawMode(){}

		public DrawMode textured(){
			textured = true;
			return this;
		}

		public DrawMode lines(){
			lines = true;
			lighting = false;
			gl_draw_mode = GL_LINES;
			return this;
		}

		public DrawMode color(){
			color = true;
			return this;
		}

		public boolean ui(){
			return this == DRAW_UI || this == DRAW_UI_LINES;
		}

		public boolean picker(){
			return this == DRAW_PICKER;
		}

		public static DrawMode get_textured(boolean bool){
			return bool ? DRAW_TEXTURED : DRAW_UNTEXTURED;
		}

	}

	public static void mode(DrawMode mode){
		MODE = mode;
	}

	public static DrawMode mode(){
		return MODE;
	}

}
