#version 330 core

layout(origin_upper_left) in vec4 gl_FragCoord;
in vec4 color;
in vec2 uv;
in vec3 fragpos;

uniform sampler2D tex_sampler;
uniform vec4 line_color;
uniform vec4 poly_color;
uniform bool textured;
//uniform bool tinted;
uniform vec4 within;

out vec4 color_out;

void main(){
    if(gl_FragCoord.x < within.x || gl_FragCoord.y < within.y || gl_FragCoord.x > within.z || gl_FragCoord.y > within.w) discard;
	if(line_color.a > 0.0) color_out = line_color;
	else{
        if(textured){
            color_out = texture(tex_sampler, uv).rgba;
            if(poly_color.a > 0.0) color_out *= poly_color;
        }
        else{
            color_out = poly_color;
        }
        if(color.a > 0.0) color_out *= color;
	}
	if(color_out.a < 0.1) discard;
}
