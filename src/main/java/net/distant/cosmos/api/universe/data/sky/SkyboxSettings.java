package net.distant.cosmos.api.universe.data.sky;

import org.joml.Vector3f;

public class SkyboxSettings {

    // never just disables the fading , day fades it during day, night fades it during night
    public enum Fade { DAY, NIGHT, NEVER }

    public Vector3f rotation =new Vector3f(); // the initial rotation
    public Vector3f speed = new Vector3f(); // the speed in pyr to rotate with time , use unit vector to match with the day cycle
    public Fade fade = Fade.NEVER;
    public boolean meteors = false; // not the weather meteors, consider them shooting stars
    // todo : allow modification to how many, with how much time they spawn in sky / calculator later

    // relative rotation applied to the host planet's own body when it appears in its own child skybox
    public Vector3f planetRotation = new Vector3f();
    // relative rotation applied on top of a rings authored rotation when rendered in a child skybox
    public Vector3f ringRotation = new Vector3f();
}
