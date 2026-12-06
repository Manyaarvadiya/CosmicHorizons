package net.distant.cosmos.api.universe.data;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.api.universe.data.sky.Skybox;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// higher documentation will be covered later when fix - making the editor
public class StarScape {

    public String name;
    public String dimensionId;
    public float dimensionGravity = Defaults.DIMENSION_GRAVITY;
    public Skybox skybox;
    public Vector3f lightColor = new Vector3f(Defaults.LIGHT_COLOR);

    public transient String folderKey;

    private volatile State bodyIndex = new State(new LinkedHashMap<>());

    private static final class State {
        final Map<String, Body> bodies;
        final List<Body> all;
        final List<Star> stars;
        final List<Planet> planets;
        final List<BlackHole> blackHoles;

        State(Map<String, Body> bodies){
            this.bodies = Collections.unmodifiableMap(bodies);
            List<Star> starList = new ArrayList<>();
            List<Planet> planetList = new ArrayList<>();
            List<BlackHole> blackHoleList = new ArrayList<>();
            for (Body member : bodies.values()) {
                if(member instanceof Star star) starList.add(star);
                else if(member instanceof Planet planet) planetList.add(planet);
                else if(member instanceof BlackHole blackHole) blackHoleList.add(blackHole);
            }
            all = Collections.unmodifiableList(new ArrayList<>(bodies.values()));
            stars = Collections.unmodifiableList(starList);
            planets = Collections.unmodifiableList(planetList);
            blackHoles = Collections.unmodifiableList(blackHoleList);
        }
    }

    public StarScape(String name) {
        this.name = name;
    }

    public String key() {
        return folderKey != null ? folderKey : name;
    }

    // interfaces to get more data
    public synchronized void put(Body body) {
        Map<String, Body> nextBodies = new LinkedHashMap<>(bodyIndex.bodies);
        nextBodies.put(body.path, body);
        bodyIndex = new State(nextBodies);
    }

    public synchronized void putAll(Collection<? extends Body> members) {
        Map<String, Body> nextBodies = new LinkedHashMap<>(bodyIndex.bodies);
        for(Body member : members) nextBodies.put(member.path, member);
        bodyIndex = new State(nextBodies);
    }

    public synchronized void remove(String path){
        if (!bodyIndex.bodies.containsKey(path)) return;
        Map<String, Body> nextBodies = new LinkedHashMap<>(bodyIndex.bodies);
        nextBodies.remove(path);
        bodyIndex = new State(nextBodies);
    }

    public void remove(Body body) {
        remove(body.path);
    }

    public Body get(String path){
        return bodyIndex.bodies.get(path);
    }

    public boolean has(String path) {
        return bodyIndex.bodies.containsKey(path);
    }

    public List<Body> all() {
        return bodyIndex.all;
    }

    public boolean isEmpty() {
        return bodyIndex.bodies.isEmpty();
    }

    public int size() {
        return bodyIndex.bodies.size();
    }

    public List<Star> stars() {
        return bodyIndex.stars;
    }

    public List<Planet> planets(){
        return bodyIndex.planets;
    }

    public List<BlackHole> blackHoles(){
        return bodyIndex.blackHoles;
    }

    public List<Body> children(String parentPath) {
        List<Body> childBodies = new ArrayList<>();
        for(Body member : bodyIndex.all) {
            if (parentPath.equals(member.parent)) childBodies.add(member);
        }
        return childBodies;
    }

    public List<Body> children(Body parent) {
        return children(parent.path);
    }

    // will be used for ems later
    public Optional<Body> parentOf(Body body){
        return body.hasParent() ? Optional.ofNullable(get(body.parent)) : Optional.empty();
    }

    // will be used for ems later
    public List<Body> roots(){
        List<Body> rootBodies = new ArrayList<>();
        for(Body member : bodyIndex.all){
            if (!member.hasParent()) rootBodies.add(member);
        }
        return rootBodies;
    }

    public Optional<Body> findByName(String name){
        for (Body member : bodyIndex.all) {
            if (name.equals(member.name)) return Optional.of(member);
        }
        return Optional.empty();
    }
}