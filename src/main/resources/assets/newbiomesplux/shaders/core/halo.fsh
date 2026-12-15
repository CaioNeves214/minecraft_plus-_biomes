#version 150

uniform sampler2D Sampler0; // depth of the solid world
uniform mat4 InverseProjMat;
uniform vec2 ScreenSize;

flat in vec3 centre;
flat in float radius;
flat in vec3 light;

out vec4 fragColor;

// The air glows as (1 - r^2)^2, with r from 0 at the centre to 1 at the edge of the ball. This is the sum of that glow
// along a straight line, up to a point s away from the one closest to the centre. side is 1 - r^2 at that closest point.
float glowUpTo(float s, float side) {
    float s2 = s * s;
    return s * (side * side - s2 * (2.0 / 3.0 * side - 0.2 * s2));
}

void main() {
    float depth = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).r;
    vec4 scene = InverseProjMat * vec4(vec3(gl_FragCoord.xy / ScreenSize, depth) * 2.0 - 1.0, 1.0);
    vec4 eye = InverseProjMat * vec4(0.0, 0.0, 1.0, 0.0); // not the origin, because walking shakes the view
    vec3 from = eye.xyz / eye.w;
    vec3 ray = scene.xyz / scene.w - from;
    float sceneDistance = length(ray);
    ray /= sceneDistance;

    vec3 toCentre = centre - from;
    float closest = dot(toCentre, ray);
    float side = 1.0 - (dot(toCentre, toCentre) - closest * closest) / (radius * radius);
    if (side <= 0.0) {
        discard;
    }

    float halfChord = sqrt(side);
    float end = min(halfChord, (sceneDistance - closest) / radius);
    if (end <= -halfChord) {
        discard;
    }

    // Around the light, a wide and faint cloud: 1 for a line through the centre with nothing in the way.
    float cloud = (glowUpTo(end, side) - glowUpTo(-halfChord, side)) * 15.0 / 16.0;
    // In the middle, a bright heart. It shows over anything less than a block ahead of it, or the luminous block would
    // be a dark shape against its own light.
    float heart = pow(side, 20.0) * clamp(sceneDistance - closest + 2.0, 0.0, 1.0);
    float glow = mix(cloud, heart, 0.7);

    // A little noise, smaller than one step of the screen's colours, hides the rings of such a soft gradient.
    float noise = fract(centre.z + 52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(light * glow + noise / 255.0, 0.0);
}
