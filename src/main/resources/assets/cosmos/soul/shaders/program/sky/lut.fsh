#version 330 core
in vec2 texCoord;
uniform vec2 OutSize;
uniform vec3 DayColor;
uniform vec3 NightColor;
uniform vec3 GlowColor;
uniform vec3 HazeColor;
uniform float Density;
out vec4 fragColor;
vec3 lighten(vec3 color,float lightenAmount) {
    return mix(color, vec3(1.0), lightenAmount);
}

// x of the lut is sun height, these are the day / sunset / night weights for it
void getWeights(float sunY, out float day, out float riseAmount, out float night) {
    const float riseStart = -0.28;
    const float riseEnd = 0.14;
    const float peakT = 0.62;
    float bandPos = clamp((sunY - riseStart) / (riseEnd - riseStart), 0.0, 1.0);
    float dayNight = smoothstep(0.0, 1.0, bandPos);
    float inBand = step(riseStart, sunY) * step(sunY, riseEnd);
    // ramps up to peakT then back down, so the sunset colours peak right about when the sun is on the horizon
    float riseShape;
    if (bandPos < peakT) {
        riseShape = bandPos / peakT;
    } else {
        riseShape = 1.0 - (bandPos - peakT) / (1.0 - peakT);
    }
    riseShape = smoothstep(0.0, 1.0, riseShape);

    // 0.92 so a bit of day / night colour allways stays under the sunset
    riseAmount=riseShape * inBand*0.92;
    day = dayNight * (1.0 - riseAmount);
    night = (1.0 - dayNight) * (1.0 - riseAmount);
}


void main(){
    vec2 pixelPos = texCoord * OutSize;
    float sunY = (pixelPos.x / OutSize.x) * 2.0 - 1.0;
    int row = int(pixelPos.y);
    float day, rise, night;
    getWeights(sunY,day,rise,night);

    vec3 zenithDay = DayColor;
    vec3 midDay = lighten(DayColor, 0.20);
    vec3 horizonDay = lighten(DayColor, 0.50);
    vec3 fogDay = lighten(horizonDay, 0.25);

    vec3 zenithRise = mix(mix(DayColor, NightColor, 0.55), HazeColor, 0.20);
    vec3 midRise = mix(HazeColor, GlowColor, 0.45);
    vec3 horizonRise = mix(GlowColor, HazeColor, 0.15);
    vec3 fogRise = lighten(horizonRise, 0.10);
    vec3 zenithNight = NightColor;
    vec3 midNight = NightColor * 1.3;
    vec3 horizonNight = NightColor * 1.8;
    vec3 fogNight = NightColor * 2.2;

    // every row is one thing the atmosphere shader samples: 0 zenith, 1 mid, 2 horizon, 3 fog, 4 glow tint, 5 scatter params
    vec3 skyColor;
    if (row == 0) {
        skyColor = day * zenithDay + rise * zenithRise + night*zenithNight;
    } else if (row == 1) {
        skyColor = day * midDay + rise * midRise + night * midNight;
    } else if (row == 2) {
        skyColor = day * horizonDay + rise * horizonRise + night * horizonNight;
    } else if (row == 3) {
        skyColor = day * fogDay + rise * fogRise + night*fogNight;
    } else if (row == 4) {
        vec3 dayGlow = vec3(0.85, 0.92, 1.0);
        skyColor = day * dayGlow + rise * GlowColor + night * NightColor;
    } else {
        // not a colour, packs glow strength / sharpness / limb warmth, sharpness is /10 here so it fits and atmosphere multiplies it back
        float glowStr = (rise * 1.05 + day * 0.10) * Density;
        float glowSharp = mix(5.5, 7.0, day);
        float limbWarm = (rise * 0.40 + day * 0.05) * Density;
        skyColor = vec3(glowStr, glowSharp / 10.0, limbWarm);
    }

    fragColor = vec4(skyColor, 1.0);
}