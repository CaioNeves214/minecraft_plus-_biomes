#version 150

in vec3 Position; // centre of the ball of light, from the camera
in vec2 UV0;      // corner of the square, as plus or minus the radius of the ball
in vec4 Color;    // alpha is the strength

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

flat out vec3 centre;
flat out float radius;
flat out vec3 light;

void main() {
    centre = (ModelViewMat * vec4(Position, 1.0)).xyz;
    radius = abs(UV0.x);
    light = Color.rgb * Color.a;

    // The square faces the camera. From up close, a ball covers more of the view than a flat disc of the same radius. The
    // extra 5% makes up for walking, which shakes the view.
    float distance = length(centre);
    vec3 forward = centre / distance;
    vec3 right = normalize(cross(forward, vec3(0.0, 1.0, 0.001)));
    vec3 up = cross(right, forward);
    float size = 1.05 * radius * distance / sqrt(distance * distance - radius * radius);
    gl_Position = ProjMat * vec4(centre + (right * sign(UV0.x) + up * sign(UV0.y)) * size, 1.0);
}
