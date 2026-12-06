package net.distant.cosmos.api.universe.data.object;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class Atmosphere {

    public float falloff = Defaults.ATMOSPHERE_FALLOFF; // density / height from surface
    public float scatter=Defaults.ATMOSPHERE_SCATTER; // how wide the scattering is
    public float thickness = Defaults.ATMOSPHERE_THICKNESS; // never used but its for color thickness
    // a +- 100 range around the wavelength still looks fine
    public Vector3f wavelength=new Vector3f(Defaults.ATMOSPHERE_WAVELENGTH); // determines the colors of the atmosphere - min 300 to max 800
}
