// 3 squarings = p^8, then 8th root
float super8ellipsoidSDF(vec2 point2D) {
    vec2 powered = abs(point2D); powered *= powered; powered *= powered; powered *= powered;
    return pow(powered.x + powered.y, 0.125);
}
float barrelShockDensity(float radial, float axialFromDisk){
    // abs() on the sqrt side below because pinched can go negative
    float pinched = axialFromDisk + (1.0 - abs(axialFromDisk)) * 0.5;
    return clamp(1.0 - length(vec2(radial, sqrt(abs(pinched)))), 0.0, 1.0);
}
