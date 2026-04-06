#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

vec4 linear_fog(vec4 inputColor, float dist, float start, float end, vec4 fogCol) {
    if (dist <= start) return inputColor;
    float fogFactor = (end - dist) / (end - start);
    return vec4(mix(fogCol.rgb, inputColor.rgb, clamp(fogFactor, 0.0, 1.0)), inputColor.a);
}

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;

    if (color.a < 0.1) {
        discard;
    }

    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}